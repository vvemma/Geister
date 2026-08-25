package geister;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 규칙 기반 간단 AI. 탐색 없이 한 수를 휴리스틱 점수로 평가해 가장 높은 수를 고른다.
 *
 * <p><b>정보 제한:</b> 자기 유령의 색만 확인하고, 상대 유령은 "위치만" 본다.
 * (사람과 같은 정보만 사용하도록 {@link #colorOfMine(Board, Position)} 로 접근을 제한)</p>
 *
 * <p><b>전략 요약:</b></p>
 * <ul>
 *   <li>탈출 가능하면 무조건 탈출 (즉시 승리)</li>
 *   <li>파란 유령은 탈출구 쪽으로 전진, 위험한 칸은 회피</li>
 *   <li>빨간 유령은 앞으로 내밀어 미끼로 사용 (상대가 잡으면 상대가 불리)</li>
 *   <li>빨강을 이미 3개 잡았으면 추가 포획을 꺼림 (4개 잡으면 패배)</li>
 * </ul>
 *
 * @since Java 17
 */
public class SimpleAI {

    private final PlayerId me;
    private final Random rnd;

    /** 직전에 둔 수. 같은 자리를 왕복하는 것을 막는 데 사용. */
    private Move lastMove;

    public SimpleAI(PlayerId me) {
        this(me, new Random());
    }

    public SimpleAI(PlayerId me, Random rnd) {
        this.me = me;
        this.rnd = rnd;
    }

    public PlayerId getPlayerId() {
        return me;
    }

    /**
     * 현재 국면에서 둘 수를 하나 고른다.
     * @param game 진행 중인 게임 (현재 차례가 이 AI여야 함)
     * @return 선택한 수
     * @throws IllegalStateException 둘 수 있는 수가 없을 경우
     */
    public Move chooseMove(Game game) {
        List<Move> legal = game.legalMoves();
        if (legal.isEmpty()) {
            throw new IllegalStateException("둘 수 있는 수가 없습니다: " + me);
        }
        List<Move> best = new ArrayList<>();
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Move move : legal) {
            double score = score(game, move);
            if (score > bestScore + 1e-9) {
                bestScore = score;
                best.clear();
                best.add(move);
            } else if (Math.abs(score - bestScore) <= 1e-9) {
                best.add(move);
            }
        }
        lastMove = best.get(rnd.nextInt(best.size()));
        return lastMove;
    }

    // ========== 평가 ==========

    private double score(Game game, Move move) {
        Board board = game.getBoard();
        Position from = move.from();
        Position to = move.to();
        GhostColor myColor = colorOfMine(board, from);
        if (myColor == null) return Double.NEGATIVE_INFINITY;

        // 1) 탈출 = 즉시 승리
        if (!to.isOnBoard()) return 100_000;

        double score = rnd.nextDouble() * 2.0; // 동점 흔들기

        Ghost target = board.get(to);
        boolean capture = target != null; // 합법 수이므로 target 은 항상 상대 유령
        if (capture) {
            long myRed = game.getPlayer(me).getCapturedRedCount();
            long myBlue = game.getPlayer(me).getCapturedBlueCount();
            if (myBlue == Game.GHOSTS_PER_COLOR - 1) {
                score += 400;  // 파랑 하나만 더 잡으면 승리 가능성
            } else if (myRed == Game.GHOSTS_PER_COLOR - 1) {
                score -= 300;  // 빨강 4개째를 잡으면 즉시 패배
            } else {
                score += 60;   // 포획은 재료 이득 + 색 정보 획득
            }
            // 상대 탈출구 근처의 상대 유령은 위협적이므로 우선 제거
            if (Game.escapeSquares(me.opponent()).contains(to)) score += 120;
            if (isNextToEscape(to, me.opponent())) score += 40;
        }

        int distBefore = distanceToNearestEscape(from);
        int distAfter = distanceToNearestEscape(to);

        if (myColor == GhostColor.BLUE) {
            score += 20 * (distBefore - distAfter);          // 탈출구로 꾸준히 전진
            if (Game.escapeSquares(me).contains(to)) score += 250; // 탈출구 도달 = 다음 턴 승리 위협
            if (isThreatened(board, to)) score -= 18;        // 위험은 피하되, 전진을 포기할 정도는 아님
            if (isThreatened(board, from) && !isThreatened(board, to)) score += 25; // 위험에서 대피
        } else {
            score += 6 * (distBefore - distAfter);           // 빨강도 전진해 압박
            if (isThreatened(board, to)) score += 15;        // 미끼: 잡히면 상대가 불리
            if (blocksOpponentEscape(to)) score += 30;       // 상대 탈출구 봉쇄
        }

        // 방금 온 자리로 되돌아가는 왕복 방지
        if (lastMove != null && to.equals(lastMove.from()) && from.equals(lastMove.to())) {
            score -= 40;
        }

        // 아군끼리 뭉쳐서 길이 막히는 것을 살짝 억제
        score -= 3 * ownNeighbourCount(board, to);
        return score;
    }

    /** 내 유령의 색만 조회한다 (상대 유령이면 null → 정보 은닉 유지). */
    private GhostColor colorOfMine(Board board, Position pos) {
        Ghost g = board.get(pos);
        return (g != null && g.owner() == me) ? g.color() : null;
    }

    /** 내 탈출구까지의 최단 맨해튼 거리. */
    private int distanceToNearestEscape(Position pos) {
        int best = Integer.MAX_VALUE;
        for (Position esc : Game.escapeSquares(me)) {
            best = Math.min(best, Math.abs(esc.row() - pos.row()) + Math.abs(esc.col() - pos.col()));
        }
        return best;
    }

    /** 해당 칸이 상대 유령과 인접해 다음 턴에 잡힐 수 있는지. */
    private boolean isThreatened(Board board, Position pos) {
        for (Direction d : Direction.values()) {
            Ghost g = board.get(pos.move(d));
            if (g != null && g.owner() != me) return true;
        }
        return false;
    }

    private int ownNeighbourCount(Board board, Position pos) {
        int count = 0;
        for (Direction d : Direction.values()) {
            Ghost g = board.get(pos.move(d));
            if (g != null && g.owner() == me) count++;
        }
        return count;
    }

    /** 상대 탈출구를 직접 막고 있는 칸인지. */
    private boolean blocksOpponentEscape(Position pos) {
        return Game.escapeSquares(me.opponent()).contains(pos) || isNextToEscape(pos, me.opponent());
    }

    private boolean isNextToEscape(Position pos, PlayerId owner) {
        for (Position esc : Game.escapeSquares(owner)) {
            if (Math.abs(esc.row() - pos.row()) + Math.abs(esc.col() - pos.col()) == 1) return true;
        }
        return false;
    }
}
