package geister;

import java.util.HashMap;
import java.util.Map;

/**
 * 콘솔 테스트용 시나리오 데모 (게임 로직 검증용).
 *
 * <p>실제 플레이는 {@link ConsoleGame} 또는 {@link GeisterGui} 를 사용한다.
 * 이 클래스는 고정된 수순을 재생하며 엔진 동작(배치/이동/포획/예외)을 확인한다.</p>
 *
 * @since Java 17
 */
public class Demo {

    public static void run() {
        Game game = new Game();

        // === 세팅 ===
        Map<Position, GhostColor> p1Setup = new HashMap<>();
        p1Setup.put(new Position(4, 1), GhostColor.BLUE);
        p1Setup.put(new Position(4, 2), GhostColor.RED);
        p1Setup.put(new Position(4, 3), GhostColor.BLUE);
        p1Setup.put(new Position(4, 4), GhostColor.RED);
        p1Setup.put(new Position(5, 1), GhostColor.RED);
        p1Setup.put(new Position(5, 2), GhostColor.BLUE);
        p1Setup.put(new Position(5, 3), GhostColor.RED);
        p1Setup.put(new Position(5, 4), GhostColor.BLUE);
        game.setupPlayer(PlayerId.PLAYER_ONE, p1Setup);

        Map<Position, GhostColor> p2Setup = new HashMap<>();
        p2Setup.put(new Position(0, 1), GhostColor.BLUE);
        p2Setup.put(new Position(0, 2), GhostColor.RED);
        p2Setup.put(new Position(0, 3), GhostColor.BLUE);
        p2Setup.put(new Position(0, 4), GhostColor.RED);
        p2Setup.put(new Position(1, 1), GhostColor.RED);
        p2Setup.put(new Position(1, 2), GhostColor.BLUE);
        p2Setup.put(new Position(1, 3), GhostColor.RED);
        p2Setup.put(new Position(1, 4), GhostColor.BLUE);
        game.setupPlayer(PlayerId.PLAYER_TWO, p2Setup);

        System.out.println("=== 세팅 완료, phase=" + game.getPhase() + " ===");
        printBoard(game);

        // 1. P1: (4,1) BLUE를 위로 (3,1)
        play(game, new Move(new Position(4, 1), Direction.UP));
        // 2. P2: (1,1) RED를 아래로 (2,1)
        play(game, new Move(new Position(1, 1), Direction.DOWN));
        // 3. P1: (3,1) BLUE를 더 위로 (2,1) → P2의 RED 잡기!
        play(game, new Move(new Position(3, 1), Direction.UP));

        System.out.println("\n=== 3수 후 ===");
        printBoard(game);
        Player p1 = game.getPlayer(PlayerId.PLAYER_ONE);
        Player p2 = game.getPlayer(PlayerId.PLAYER_TWO);
        System.out.println("PLAYER_ONE: " + p1);
        System.out.println("PLAYER_TWO: " + p2);
        System.out.println("현재 차례: " + game.getCurrentPlayer());
        System.out.println("phase: " + game.getPhase());

        // 합법 수 목록 출력 예시
        System.out.println("\nP2의 합법 수 개수: " + game.legalMoves().size());

        // === 위법 수 테스트 ===
        System.out.println("\n=== 위법 수 테스트 ===");
        try {
            game.makeMove(new Move(new Position(4, 4), Direction.UP)); // 내 차례는 P2인데 P1 말 이동
        } catch (IllegalArgumentException e) {
            System.out.println("[OK] 예외 발생 (예상대로): " + e.getMessage());
        }
    }

    static void play(Game game, Move move) {
        System.out.println(game.getCurrentPlayer() + " 가 " + move.from() + " → " + move.direction());
        game.makeMove(move);
    }

    static void printBoard(Game game) {
        Board b = game.getBoard();
        System.out.print("    ");
        for (int c = 0; c < Board.SIZE; c++) System.out.print(" " + c + " ");
        System.out.println();

        for (int r = 0; r < Board.SIZE; r++) {
            System.out.print(" " + r + " ");
            for (int c = 0; c < Board.SIZE; c++) {
                Position pos = new Position(r, c);
                Ghost g = b.get(pos);
                String cell;
                if (g != null) {
                    cell = g.toString();
                } else if (isEscapeCorner(pos)) {
                    cell = " *";
                } else {
                    cell = " .";
                }
                System.out.print(" " + cell);
            }
            System.out.println();
        }
    }

    static boolean isEscapeCorner(Position p) {
        return (p.row() == 0 || p.row() == Board.SIZE - 1) && (p.col() == 0 || p.col() == Board.SIZE - 1);
    }
}
