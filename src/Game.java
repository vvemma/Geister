package geister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 게임 본체. 보드의 상태와 플레이어들을 관리하며, 세팅 → 진행 → 종료를 담당.
 *
 * <p><b>역할:</b></p>
 * <ul>
 *   <li>게임 상태 관리 (세팅/진행/종료)</li>
 *   <li>플레이어 턴 관리</li>
 *   <li>이동 검증 및 실행</li>
 *   <li>승리 조건 판정</li>
 * </ul>
 *
 * <p><b>사용 흐름:</b></p>
 * <pre>
 *   Game g = new Game();
 *   g.setupPlayer(PLAYER_ONE, placement1);
 *   g.setupPlayer(PLAYER_TWO, placement2);
 *   // phase == PLAYING
 *   while (g.getPhase() == GamePhase.PLAYING) {
 *       g.makeMove(new Move(from, dir));
 *   }
 *   // g.getWinner(), g.getWinCondition()
 * </pre>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>{@link #getBoard()} - 보드 상태 표시</li>
 *   <li>{@link #getPlayer(PlayerId)} - 플레이어 정보 표시</li>
 *   <li>{@link #legalMoves()} - 가능한 수 하이라이트</li>
 *   <li>{@link #makeMove(Move)} - 이동 실행</li>
 * </ul>
 *
 * @since Java 17
 */
public class Game {

    public static final int GHOSTS_PER_COLOR = 4;
    public static final int TOTAL_GHOSTS_PER_PLAYER = 8;

    /**
     * 포획도 탈출도 없이 이만큼 수가 진행되면 무승부로 종료한다.
     * (서로 피하기만 해서 게임이 끝나지 않는 상황 방지)
     */
    public static final int MAX_MOVES_WITHOUT_PROGRESS = 120;

    private final Board board = new Board();

    /** 각 플레이어 객체. */
    private final Map<PlayerId, Player> players = new EnumMap<>(PlayerId.class);

    /** 세팅이 끝난 플레이어 추적. */
    private final EnumSet<PlayerId> setupDone = EnumSet.noneOf(PlayerId.class);

    /** 이동 기록 (undo/리플레이/디버깅 용). */
    private final List<Move> history = new ArrayList<>();

    /** 마지막 포획/탈출 이후 진행된 수. 무승부 판정에 사용. */
    private int movesSinceProgress = 0;

    private GamePhase phase = GamePhase.SETUP;
    private PlayerId currentPlayerId = PlayerId.PLAYER_ONE;
    private PlayerId winner = null;
    private WinCondition winCondition = null;

    public Game() {
        for (PlayerId id : PlayerId.values()) {
            players.put(id, new Player(id));
        }
    }

    // ========== 정적: 영역/탈출구 계산 ==========

    /** 플레이어가 초기 배치할 수 있는 칸들 (가로 4 × 세로 2 = 8칸). */
    public static Set<Position> setupZone(PlayerId player) {
        Set<Position> zone = new HashSet<>();
        int[] rows = (player == PlayerId.PLAYER_ONE)
                ? new int[]{4, 5}
                : new int[]{0, 1};
        for (int r : rows) {
            for (int c = 1; c <= 4; c++) {
                zone.add(new Position(r, c));
            }
        }
        return zone;
    }

    /**
     * 플레이어의 탈출구 위치. 자기 파란 유령이 이 칸에서 다음 차례에 보드 밖으로 나가면 탈출 성공.
     * 내 탈출구 = 상대 진영 양쪽 끝 모서리.
     */
    public static Set<Position> escapeSquares(PlayerId player) {
        int row = (player == PlayerId.PLAYER_ONE) ? 0 : 5;
        return Set.of(new Position(row, 0), new Position(row, 5));
    }

    // ========== 세팅 단계 ==========

    /**
     * 플레이어가 자기 유령 8개를 한 번에 배치.
     * placement: 위치 → 색상. 정확히 파랑 4 + 빨강 4, 모든 위치가 setupZone 안이어야 함.
     */
    public void setupPlayer(PlayerId player, Map<Position, GhostColor> placement) {
        if (phase != GamePhase.SETUP) {
            throw new IllegalStateException("세팅 단계가 아닙니다. 현재 phase = " + phase);
        }
        if (setupDone.contains(player)) {
            throw new IllegalStateException(player + " 는 이미 세팅을 완료했습니다.");
        }
        validatePlacement(player, placement);

        for (var entry : placement.entrySet()) {
            board.set(entry.getKey(), new Ghost(player, entry.getValue()));
        }
        setupDone.add(player);

        if (setupDone.size() == 2) {
            phase = GamePhase.PLAYING;
        }
    }

    private void validatePlacement(PlayerId player, Map<Position, GhostColor> placement) {
        if (placement.size() != TOTAL_GHOSTS_PER_PLAYER) {
            throw new IllegalArgumentException(
                "유령 " + TOTAL_GHOSTS_PER_PLAYER + "개를 배치해야 합니다. 받은 개수: " + placement.size());
        }

        long blue = placement.values().stream().filter(c -> c == GhostColor.BLUE).count();
        long red = placement.values().stream().filter(c -> c == GhostColor.RED).count();
        if (blue != GHOSTS_PER_COLOR || red != GHOSTS_PER_COLOR) {
            throw new IllegalArgumentException(
                "파랑 " + GHOSTS_PER_COLOR + "개, 빨강 " + GHOSTS_PER_COLOR + "개를 배치해야 합니다. "
                + "받은 파랑=" + blue + ", 빨강=" + red);
        }

        Set<Position> zone = setupZone(player);
        for (Position pos : placement.keySet()) {
            if (!zone.contains(pos)) {
                throw new IllegalArgumentException(player + " 의 배치 영역이 아닙니다: " + pos);
            }
        }
    }

    // ========== 이동 검증 ==========

    /**
     * 이 수가 합법인지 검사. 합법이면 Optional.empty(), 위법이면 사유 문자열 반환.
     * GUI에서 "이 칸으로 이동 가능한지" 미리 보여주는 데 사용.
     */
    public Optional<String> validateMove(Move move) {
        if (phase != GamePhase.PLAYING) {
            return Optional.of("게임 진행 단계가 아닙니다 (phase=" + phase + ")");
        }
        Position from = move.from();
        Ghost ghost = board.get(from);
        if (ghost == null) {
            return Optional.of("출발 칸에 유령이 없습니다: " + from);
        }
        if (ghost.owner() != currentPlayerId) {
            return Optional.of("내 유령이 아닙니다: " + from);
        }

        Position to = move.to();

        if (!to.isOnBoard()) {
            // 보드 밖으로 = 탈출 시도
            if (!isValidEscape(from, ghost)) {
                return Optional.of("탈출 조건이 아닙니다 (파란 유령이 자기 탈출구에 있어야 함): " + from);
            }
            return Optional.empty();
        }

        // 보드 안으로 일반 이동
        Ghost target = board.get(to);
        if (target != null && target.owner() == currentPlayerId) {
            return Optional.of("내 유령이 있는 칸으로 이동할 수 없습니다: " + to);
        }
        return Optional.empty();
    }

    public boolean isLegalMove(Move move) {
        return validateMove(move).isEmpty();
    }

    /** 현재 플레이어가 둘 수 있는 모든 합법 수 (AI/힌트용). */
    public List<Move> legalMoves() {
        List<Move> result = new ArrayList<>();
        if (phase != GamePhase.PLAYING) return result;
        for (Position p : board.findGhostsOf(currentPlayerId)) {
            for (Direction d : Direction.values()) {
                Move m = new Move(p, d);
                if (isLegalMove(m)) result.add(m);
            }
        }
        return result;
    }

    private boolean isValidEscape(Position from, Ghost ghost) {
        return ghost.color() == GhostColor.BLUE
            && escapeSquares(ghost.owner()).contains(from);
    }

    // ========== 이동 실행 ==========

    /**
     * 이동을 실제로 수행. 위법 수면 IllegalArgumentException.
     * 이동 후 승리 판정, 차례 넘김까지 모두 처리.
     */
    public void makeMove(Move move) {
        Optional<String> error = validateMove(move);
        if (error.isPresent()) {
            throw new IllegalArgumentException("위법 수: " + error.get());
        }

        Position from = move.from();
        Position to = move.to();
        Ghost ghost = board.get(from);
        Player currentPlayer = players.get(currentPlayerId);

        history.add(move);

        // 1) 탈출 처리
        if (!to.isOnBoard()) {
            board.remove(from);
            currentPlayer.addEscapedGhost(ghost);
            winner = currentPlayerId;
            winCondition = WinCondition.ESCAPE;
            phase = GamePhase.FINISHED;
            return;
        }

        // 2) 일반 이동 (필요시 포획)
        board.remove(from);
        Ghost target = board.remove(to); // 비어있으면 null
        if (target != null) {
            currentPlayer.addCapturedGhost(target);
        }
        board.set(to, ghost);

        // 3) 포획 결과로 승리 조건이 충족됐는지 검사
        if (target != null) {
            movesSinceProgress = 0;
            checkWinAfterCapture();
        } else {
            movesSinceProgress++;
            if (movesSinceProgress >= MAX_MOVES_WITHOUT_PROGRESS) {
                winner = null;
                winCondition = WinCondition.DRAW;
                phase = GamePhase.FINISHED;
            }
        }

        if (phase != GamePhase.FINISHED) {
            currentPlayerId = currentPlayerId.opponent();
        }
    }

    private void checkWinAfterCapture() {
        Player currentPlayer = players.get(currentPlayerId);

        long blueCaptured = currentPlayer.getCapturedBlueCount();
        if (blueCaptured >= GHOSTS_PER_COLOR) {
            winner = currentPlayerId;
            winCondition = WinCondition.CAPTURE_ALL_BLUE;
            phase = GamePhase.FINISHED;
            return;
        }

        long redCaptured = currentPlayer.getCapturedRedCount();
        if (redCaptured >= GHOSTS_PER_COLOR) {
            // 내가 상대 빨강 4개를 다 잡았다 → 즉시 패배 → 상대 승
            winner = currentPlayerId.opponent();
            winCondition = WinCondition.OPPONENT_CAPTURED_ALL_RED;
            phase = GamePhase.FINISHED;
        }
    }

    // ========== Getters ==========

    /**
     * 게임 보드 반환.
     * @return 게임 보드
     */
    public Board getBoard() {
        return board;
    }

    /**
     * 현재 게임 단계 반환.
     * @return 게임 단계 (SETUP/PLAYING/FINISHED)
     */
    public GamePhase getPhase() {
        return phase;
    }

    /**
     * 현재 턴 플레이어 ID 반환.
     * @return 현재 플레이어 ID
     */
    public PlayerId getCurrentPlayer() {
        return currentPlayerId;
    }

    /**
     * 승자 플레이어 ID 반환.
     * @return 승자 ID (게임이 끝나지 않았으면 null)
     */
    public PlayerId getWinner() {
        return winner;
    }

    /**
     * 승리 조건 반환.
     * @return 승리 조건 (게임이 끝나지 않았으면 null)
     */
    public WinCondition getWinCondition() {
        return winCondition;
    }

    /**
     * 이동 기록 반환.
     * @return 이동 기록의 불변 리스트
     */
    public List<Move> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * 마지막 포획/탈출 이후 진행된 수.
     * @return 진전 없이 진행된 수 ({@link #MAX_MOVES_WITHOUT_PROGRESS} 도달 시 무승부)
     */
    public int getMovesSinceProgress() {
        return movesSinceProgress;
    }

    /**
     * 플레이어 객체 반환.
     * @param playerId 플레이어 ID
     * @return 플레이어 객체
     */
    public Player getPlayer(PlayerId playerId) {
        return players.get(playerId);
    }

    /**
     * 플레이어가 포획한 유령 목록 (편의 메서드).
     * @param playerId 플레이어 ID
     * @return 포획한 유령들의 불변 리스트
     * @deprecated {@link #getPlayer(PlayerId)}를 사용하고 {@link Player#getCapturedGhosts()}를 호출하세요
     */
    @Deprecated(since = "2.0")
    public List<Ghost> getCapturedBy(PlayerId playerId) {
        return players.get(playerId).getCapturedGhosts();
    }

    /**
     * 플레이어가 탈출시킨 유령 목록 (편의 메서드).
     * @param playerId 플레이어 ID
     * @return 탈출시킨 유령들의 불변 리스트
     * @deprecated {@link #getPlayer(PlayerId)}를 사용하고 {@link Player#getEscapedGhosts()}를 호출하세요
     */
    @Deprecated(since = "2.0")
    public List<Ghost> getEscapedBy(PlayerId playerId) {
        return players.get(playerId).getEscapedGhosts();
    }
}
