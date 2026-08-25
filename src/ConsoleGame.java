package geister;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * 콘솔에서 실제로 플레이할 수 있는 가이스터 게임 루프.
 *
 * <p><b>좌표 표기:</b> 열은 A~F, 행은 1~6 (예: {@code B5}).
 * 내부 {@link Position}(row 0~5, col 0~5)과의 변환은 이 클래스가 담당한다.</p>
 *
 * <p><b>입력 형식:</b> {@code <칸> <방향>} (예: {@code B5 U}).
 * 방향은 U/D/L/R, W/A/S, up/down/left/right, 위/아래/왼쪽/오른쪽 모두 허용.</p>
 *
 * @since Java 17
 */
public class ConsoleGame {

    /** 대전 모드. */
    public enum Mode {
        /** 한 화면에서 두 사람이 번갈아 플레이 (핫싯). */
        HUMAN_VS_HUMAN,
        /** 사람(PLAYER_ONE) 대 컴퓨터(PLAYER_TWO). */
        HUMAN_VS_AI,
        /** 컴퓨터끼리 대전 관전. */
        AI_VS_AI
    }

    private static final String[] COL_LABELS = {"A", "B", "C", "D", "E", "F"};

    private final Game game = new Game();
    private final Mode mode;
    private final BufferedReader in;
    private final Map<PlayerId, SimpleAI> ais = new EnumMap<>(PlayerId.class);
    private final Random rnd = new Random();

    /** true 면 상대 유령 색까지 전부 표시 (관전/디버깅용). */
    private boolean revealAll;

    /** 같은 국면을 연속으로 두 번 출력하지 않기 위한 표시. */
    private int lastPrintedPly = -1;

    public ConsoleGame(Mode mode) {
        this(mode, new BufferedReader(new InputStreamReader(System.in)));
    }

    public ConsoleGame(Mode mode, BufferedReader in) {
        this.mode = mode;
        this.in = in;
        switch (mode) {
            case HUMAN_VS_AI -> ais.put(PlayerId.PLAYER_TWO, new SimpleAI(PlayerId.PLAYER_TWO));
            case AI_VS_AI -> {
                ais.put(PlayerId.PLAYER_ONE, new SimpleAI(PlayerId.PLAYER_ONE));
                ais.put(PlayerId.PLAYER_TWO, new SimpleAI(PlayerId.PLAYER_TWO));
            }
            case HUMAN_VS_HUMAN -> { /* 사람 둘 */ }
        }
        this.revealAll = (mode == Mode.AI_VS_AI);
    }

    // ========== 진행 ==========

    /** 세팅 → 대국 → 결과 출력까지 한 판을 전부 진행한다. */
    public void run() {
        printRules();
        if (!setupPhase()) {
            System.out.println("게임을 종료합니다.");
            return;
        }
        playLoop();
        printResult();
    }

    private boolean isAi(PlayerId id) {
        return ais.containsKey(id);
    }

    private String nameOf(PlayerId id) {
        String base = (id == PlayerId.PLAYER_ONE) ? "P1(아래쪽)" : "P2(위쪽)";
        return isAi(id) ? base + "[AI]" : base;
    }

    // ========== 세팅 단계 ==========

    private boolean setupPhase() {
        for (PlayerId id : PlayerId.values()) {
            Map<Position, GhostColor> placement;
            if (isAi(id)) {
                placement = randomPlacement(id);
                System.out.println("\n" + nameOf(id) + " 배치 완료 (랜덤).");
            } else {
                placement = askPlacement(id);
                if (placement == null) return false;
            }
            game.setupPlayer(id, placement);
        }
        System.out.println("\n=== 세팅 완료! 게임을 시작합니다 ===");
        return true;
    }

    /**
     * 사람 플레이어에게 배치를 입력받는다.
     * @return 배치 맵, 사용자가 종료를 선택하면 null
     */
    private Map<Position, GhostColor> askPlacement(PlayerId id) {
        while (true) {
            if (mode == Mode.HUMAN_VS_HUMAN) clearScreen();
            System.out.println("\n===== " + nameOf(id) + " 유령 배치 =====");
            printSetupZone(id);
            System.out.println("파란 유령 4개를 놓을 칸을 고르세요. 나머지 4칸은 자동으로 빨간 유령이 됩니다.");
            String line = prompt("예: B5 C5 D6 E6   ('r' 랜덤 / 'q' 종료) > ");
            if (line == null || line.equalsIgnoreCase("q")) return null;
            if (line.equalsIgnoreCase("r") || line.isEmpty()) {
                Map<Position, GhostColor> p = randomPlacement(id);
                printPlacement(p);
                if (confirm("이 배치로 시작할까요? (y/n) > ")) return p;
                continue;
            }

            Set<Position> zone = Game.setupZone(id);
            String[] tokens = line.trim().split("[\\s,]+");
            if (tokens.length != Game.GHOSTS_PER_COLOR) {
                System.out.println("! 정확히 " + Game.GHOSTS_PER_COLOR + "칸을 입력하세요. (입력: " + tokens.length + "칸)");
                continue;
            }
            Set<Position> blues = new LinkedHashSet<>();
            boolean ok = true;
            for (String t : tokens) {
                Position p = parsePosition(t);
                if (p == null) {
                    System.out.println("! 좌표를 알 수 없습니다: " + t + " (예: B5)");
                    ok = false;
                    break;
                }
                if (!zone.contains(p)) {
                    System.out.println("! 배치 영역이 아닙니다: " + format(p));
                    ok = false;
                    break;
                }
                if (!blues.add(p)) {
                    System.out.println("! 같은 칸을 두 번 입력했습니다: " + format(p));
                    ok = false;
                    break;
                }
            }
            if (!ok) continue;

            Map<Position, GhostColor> placement = new HashMap<>();
            for (Position p : zone) {
                placement.put(p, blues.contains(p) ? GhostColor.BLUE : GhostColor.RED);
            }
            printPlacement(placement);
            if (confirm("이 배치로 시작할까요? (y/n) > ")) return placement;
        }
    }

    private Map<Position, GhostColor> randomPlacement(PlayerId id) {
        List<Position> zone = new ArrayList<>(Game.setupZone(id));
        zone.sort((a, b) -> a.row() != b.row() ? a.row() - b.row() : a.col() - b.col());
        java.util.Collections.shuffle(zone, rnd);
        Map<Position, GhostColor> placement = new HashMap<>();
        for (int i = 0; i < zone.size(); i++) {
            placement.put(zone.get(i), i < Game.GHOSTS_PER_COLOR ? GhostColor.BLUE : GhostColor.RED);
        }
        return placement;
    }

    private void printSetupZone(PlayerId id) {
        Set<Position> zone = Game.setupZone(id);
        System.out.println("  배치 가능 영역:");
        printHeader();
        for (int r = 0; r < Board.SIZE; r++) {
            StringBuilder sb = new StringBuilder(" " + (r + 1) + " |");
            for (int c = 0; c < Board.SIZE; c++) {
                Position p = new Position(r, c);
                if (zone.contains(p)) sb.append(" ").append(COL_LABELS[c]).append(r + 1);
                else if (isEscapeCorner(p)) sb.append("  *");
                else sb.append("  .");
            }
            System.out.println(sb.append(" |"));
        }
        printFooter();
    }

    private void printPlacement(Map<Position, GhostColor> placement) {
        System.out.println("  선택한 배치:");
        printHeader();
        for (int r = 0; r < Board.SIZE; r++) {
            StringBuilder sb = new StringBuilder(" " + (r + 1) + " |");
            for (int c = 0; c < Board.SIZE; c++) {
                GhostColor color = placement.get(new Position(r, c));
                if (color == null) sb.append("  .");
                else sb.append(color == GhostColor.BLUE ? "  B" : "  R");
            }
            System.out.println(sb.append(" |"));
        }
        printFooter();
    }

    // ========== 대국 루프 ==========

    private void playLoop() {
        while (game.getPhase() == GamePhase.PLAYING) {
            PlayerId cur = game.getCurrentPlayer();
            List<Move> legal = game.legalMoves();
            if (legal.isEmpty()) {
                System.out.println("\n" + nameOf(cur) + " 는 둘 수 있는 수가 없습니다. 무승부로 종료합니다.");
                return;
            }
            if (isAi(cur)) {
                aiTurn(cur);
            } else {
                if (!humanTurn(cur)) return; // 사용자가 종료 선택
            }
        }
    }

    private void aiTurn(PlayerId id) {
        Move move = ais.get(id).chooseMove(game);
        System.out.println("\n" + nameOf(id) + " 의 수: " + describe(move));
        game.makeMove(move);
        // 관전 모드가 아니면 사람 시점으로만 출력한다 (AI 유령의 색을 노출하지 않기 위해)
        printBoard(humanViewer(), mode == Mode.AI_VS_AI);
        if (mode == Mode.AI_VS_AI) sleep(300);
    }

    /** 화면을 보는 사람. AI 대전에서는 사람 쪽, 관전 모드에서는 PLAYER_ONE 기준. */
    private PlayerId humanViewer() {
        for (PlayerId id : PlayerId.values()) {
            if (!isAi(id)) return id;
        }
        return PlayerId.PLAYER_ONE;
    }

    /**
     * 사람 플레이어의 한 턴.
     * @return 계속 진행하면 true, 사용자가 종료를 선택하면 false
     */
    private boolean humanTurn(PlayerId id) {
        if (mode == Mode.HUMAN_VS_HUMAN) {
            clearScreen();
            System.out.println("===== " + nameOf(id) + " 차례입니다. 상대가 보지 않게 하세요. =====");
            if (prompt("준비되면 엔터 > ") == null) return false;
            printBoard(id, false);
        } else if (lastPrintedPly != game.getHistory().size()) {
            printBoard(id, false);
        }

        while (true) {
            List<Move> escapes = game.legalMoves().stream().filter(m -> !m.to().isOnBoard()).toList();
            if (!escapes.isEmpty()) {
                System.out.println("** 탈출 가능! " + format(escapes.get(0).from())
                        + " 의 파란 유령을 보드 밖으로 내보내면 승리합니다. **");
            }
            String line = prompt(nameOf(id) + " 수 입력 (예: B5 U, 'help' 도움말) > ");
            if (line == null || line.equalsIgnoreCase("q") || line.equalsIgnoreCase("quit")) {
                System.out.println("게임을 종료합니다.");
                return false;
            }
            if (line.isEmpty()) continue;

            switch (line.toLowerCase()) {
                case "help", "h", "?" -> {
                    printHelp();
                    continue;
                }
                case "board", "b" -> {
                    printBoard(id, false);
                    continue;
                }
                case "moves", "m" -> {
                    printLegalMoves();
                    continue;
                }
                case "reveal" -> {
                    revealAll = !revealAll;
                    System.out.println("상대 유령 색 표시: " + (revealAll ? "ON" : "OFF"));
                    printBoard(id, false);
                    continue;
                }
                default -> { /* 아래에서 수로 해석 */ }
            }

            Move move = parseMove(line);
            if (move == null) {
                System.out.println("! 입력을 이해하지 못했습니다. 예: B5 U   ('help' 로 도움말)");
                continue;
            }
            Optional<String> error = game.validateMove(move);
            if (error.isPresent()) {
                System.out.println("! " + error.get());
                continue;
            }
            System.out.println("→ " + describe(move));
            game.makeMove(move);
            return true;
        }
    }

    // ========== 출력 ==========

    /**
     * 보드를 {@code viewer} 시점으로 출력한다. 상대 유령의 색은 {@code ?} 로 가려진다.
     * @param viewer 보는 사람
     * @param showBoth 게임이 끝났거나 관전 모드일 때 양쪽 색을 모두 표시
     */
    private void printBoard(PlayerId viewer, boolean showBoth) {
        boolean reveal = showBoth || revealAll || game.getPhase() == GamePhase.FINISHED;
        lastPrintedPly = game.getHistory().size();
        Board b = game.getBoard();
        System.out.println();
        printHeader();
        for (int r = 0; r < Board.SIZE; r++) {
            StringBuilder sb = new StringBuilder(" " + (r + 1) + " |");
            for (int c = 0; c < Board.SIZE; c++) {
                Position p = new Position(r, c);
                Ghost g = b.get(p);
                if (g == null) {
                    sb.append(isEscapeCorner(p) ? "  *" : "  .");
                } else if (g.owner() == viewer || reveal) {
                    sb.append(" ").append(g.color() == GhostColor.BLUE ? "B" : "R")
                      .append(g.owner() == PlayerId.PLAYER_ONE ? "1" : "2");
                } else {
                    sb.append(" ?").append(g.owner() == PlayerId.PLAYER_ONE ? "1" : "2");
                }
            }
            System.out.println(sb.append(" |"));
        }
        printFooter();
        System.out.println("  * = 탈출구 | B1/R1 = P1 유령, B2/R2 = P2 유령, ?n = 색이 숨겨진 상대 유령");
        printScore();
    }

    private void printScore() {
        for (PlayerId id : PlayerId.values()) {
            Player p = game.getPlayer(id);
            System.out.println("  " + nameOf(id)
                    + " 잡은 유령: 파랑 " + p.getCapturedBlueCount() + " / 빨강 " + p.getCapturedRedCount()
                    + "  (탈출 " + p.getEscapedCount() + ")");
        }
        System.out.println("  현재 차례: " + nameOf(game.getCurrentPlayer())
                + "  |  진행된 수: " + game.getHistory().size()
                + "  |  무승부까지: " + (Game.MAX_MOVES_WITHOUT_PROGRESS - game.getMovesSinceProgress()) + "수");
    }

    private void printLegalMoves() {
        List<Move> moves = game.legalMoves();
        System.out.println("가능한 수 " + moves.size() + "개:");
        StringBuilder sb = new StringBuilder("  ");
        for (int i = 0; i < moves.size(); i++) {
            sb.append(String.format("%-22s", describe(moves.get(i))));
            if (i % 3 == 2) {
                System.out.println(sb);
                sb = new StringBuilder("  ");
            }
        }
        if (!sb.toString().isBlank()) System.out.println(sb);
    }

    private void printResult() {
        if (game.getPhase() != GamePhase.FINISHED) return;
        System.out.println("\n================ 게임 종료 ================");
        printBoard(PlayerId.PLAYER_ONE, true);
        if (game.getWinCondition() == WinCondition.DRAW) {
            System.out.println("\n>>> 무승부 (" + Game.MAX_MOVES_WITHOUT_PROGRESS + "수 동안 포획/탈출 없음)");
        } else {
            String reason = switch (game.getWinCondition()) {
                case ESCAPE -> "파란 유령이 탈출구로 빠져나감";
                case CAPTURE_ALL_BLUE -> "상대의 파란 유령 4개를 모두 잡음";
                case OPPONENT_CAPTURED_ALL_RED -> "상대가 빨간 유령 4개를 모두 잡아버림";
                case DRAW -> "";
            };
            System.out.println("\n>>> 승자: " + nameOf(game.getWinner()) + "  (" + reason + ")");
        }
        System.out.println("==========================================");
    }

    private void printRules() {
        System.out.println("""

                ============ 가이스터 (Geister) ============
                 6x6 보드. 각자 파란 유령 4 + 빨간 유령 4를 놓고 시작합니다.
                 상대 유령의 색은 보이지 않습니다 (?로 표시).
                 한 턴에 유령 하나를 상하좌우 한 칸 움직입니다.
                 상대 유령이 있는 칸으로 가면 그 유령을 잡습니다.

                 승리 조건 (셋 중 하나)
                  1) 내 파란 유령이 상대 진영 끝 모서리(*)에서 보드 밖으로 탈출
                  2) 상대의 파란 유령 4개를 모두 잡음
                  3) 상대가 내 빨간 유령 4개를 모두 잡음  <- 빨강을 다 잡으면 진다!

                 P1은 아래쪽(5~6행)에서 시작해 위쪽 모서리(A1/F1)로 탈출합니다.
                 P2는 위쪽(1~2행)에서 시작해 아래쪽 모서리(A6/F6)로 탈출합니다.
                ===========================================
                """);
    }

    private void printHelp() {
        System.out.println("""
                  [수 두기]   <칸> <방향>      예: B5 U, e2 down, C4 왼쪽
                              방향: U/D/L/R, W/A/S, up/down/left/right, 위/아래/왼쪽/오른쪽
                  [탈출]      내 파란 유령이 탈출구(*)에 있을 때 보드 밖 방향으로 이동
                  [명령어]    board(b) 보드 다시 보기 | moves(m) 가능한 수 목록
                              reveal 상대 색 표시 토글(연습용) | help(h) 도움말 | q 종료
                """);
    }

    private void printHeader() {
        StringBuilder sb = new StringBuilder("     ");
        for (String label : COL_LABELS) sb.append("  ").append(label);
        System.out.println(sb);
        System.out.println("   +" + "-".repeat(Board.SIZE * 3 + 1) + "+");
    }

    private void printFooter() {
        System.out.println("   +" + "-".repeat(Board.SIZE * 3 + 1) + "+");
    }

    private void clearScreen() {
        System.out.println("\n".repeat(40));
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ========== 입력 파싱 ==========

    private String prompt(String message) {
        System.out.print(message);
        System.out.flush();
        try {
            String line = in.readLine();
            return line == null ? null : line.trim();
        } catch (IOException e) {
            return null;
        }
    }

    private boolean confirm(String message) {
        String line = prompt(message);
        return line != null && (line.isEmpty() || line.equalsIgnoreCase("y") || line.equalsIgnoreCase("yes"));
    }

    /**
     * "B5 U" 같은 입력을 Move 로 변환.
     * @return 해석 실패 시 null
     */
    static Move parseMove(String input) {
        String s = input.trim();
        String[] parts = s.split("[\\s,]+");
        String posToken;
        String dirToken;
        if (parts.length >= 2) {
            posToken = parts[0];
            dirToken = parts[1];
        } else if (s.length() >= 3) {
            posToken = s.substring(0, 2);
            dirToken = s.substring(2);
        } else {
            return null;
        }
        Position from = parsePosition(posToken);
        Direction dir = parseDirection(dirToken);
        if (from == null || dir == null) return null;
        return new Move(from, dir);
    }

    /**
     * "B5" (열 A~F + 행 1~6) 또는 "r,c" (0-based) 형식의 좌표 파싱.
     * @return 해석 실패 시 null
     */
    static Position parsePosition(String token) {
        String t = token.trim().toUpperCase();
        if (t.length() == 2 && t.charAt(0) >= 'A' && t.charAt(0) <= 'F'
                && t.charAt(1) >= '1' && t.charAt(1) <= '6') {
            return new Position(t.charAt(1) - '1', t.charAt(0) - 'A');
        }
        // "5B" 처럼 뒤집어 입력한 경우도 허용
        if (t.length() == 2 && t.charAt(1) >= 'A' && t.charAt(1) <= 'F'
                && t.charAt(0) >= '1' && t.charAt(0) <= '6') {
            return new Position(t.charAt(0) - '1', t.charAt(1) - 'A');
        }
        return null;
    }

    /** 다양한 방향 표기를 {@link Direction} 으로 변환. 실패 시 null. */
    static Direction parseDirection(String token) {
        return switch (token.trim().toLowerCase()) {
            case "u", "w", "up", "위", "상", "위쪽", "8" -> Direction.UP;
            case "d", "s", "down", "아래", "하", "아래쪽", "2" -> Direction.DOWN;
            case "l", "a", "left", "왼", "좌", "왼쪽", "4" -> Direction.LEFT;
            case "r", "right", "오", "우", "오른쪽", "6" -> Direction.RIGHT;
            default -> null;
        };
    }

    /** 사람이 읽기 좋은 수 표기: {@code B5 → B4 (위)}. */
    static String describe(Move move) {
        String dir = switch (move.direction()) {
            case UP -> "위";
            case DOWN -> "아래";
            case LEFT -> "왼쪽";
            case RIGHT -> "오른쪽";
        };
        String to = move.to().isOnBoard() ? format(move.to()) : "보드 밖(탈출!)";
        return format(move.from()) + " → " + to + " (" + dir + ")";
    }

    /** {@link Position} 을 "B5" 표기로 변환. */
    static String format(Position p) {
        if (!p.isOnBoard()) return "밖" + p;
        return COL_LABELS[p.col()] + (p.row() + 1);
    }

    private static boolean isEscapeCorner(Position p) {
        return (p.row() == 0 || p.row() == Board.SIZE - 1)
                && (p.col() == 0 || p.col() == Board.SIZE - 1);
    }
}
