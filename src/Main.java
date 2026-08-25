package geister;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * 게임 실행 진입점(런처).
 *
 * <p><b>실행 방법</b></p>
 * <pre>
 *   javac -d out src/*.java
 *   java -cp out geister.Main            # 모드 선택 메뉴
 *   java -cp out geister.Main --gui      # GUI 바로 실행
 *   java -cp out geister.Main --console  # 콘솔 2인 대전
 *   java -cp out geister.Main --ai       # 콘솔 사람 vs 컴퓨터
 *   java -cp out geister.Main --watch    # 컴퓨터끼리 대전 관전
 *   java -cp out geister.Main --demo     # 엔진 동작 데모 (자동 시나리오)
 * </pre>
 *
 * <p>구성 요소: 규칙 엔진 {@link Game}, 콘솔 UI {@link ConsoleGame},
 * 그래픽 UI {@link GeisterGui}, 컴퓨터 플레이어 {@link SimpleAI}.</p>
 *
 * @since Java 17
 */
public class Main {

    public static void main(String[] args) {
        String option = (args.length > 0) ? args[0].toLowerCase() : null;
        if (option != null) {
            switch (option) {
                case "--gui", "-g", "gui" -> { GeisterGui.launch(); return; }
                case "--console", "-c", "console", "--pvp" -> { new ConsoleGame(ConsoleGame.Mode.HUMAN_VS_HUMAN).run(); return; }
                case "--ai", "-a", "ai" -> { new ConsoleGame(ConsoleGame.Mode.HUMAN_VS_AI).run(); return; }
                case "--watch", "-w", "watch" -> { new ConsoleGame(ConsoleGame.Mode.AI_VS_AI).run(); return; }
                case "--demo", "-d", "demo" -> { Demo.run(); return; }
                case "--help", "-h", "help" -> { printUsage(); return; }
                default -> {
                    System.out.println("알 수 없는 옵션: " + option);
                    printUsage();
                    return;
                }
            }
        }
        menu();
    }

    /** 인자 없이 실행했을 때의 모드 선택 메뉴. */
    private static void menu() {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        System.out.println("""

                ####################################
                #        가이스터 (Geister)        #
                ####################################
                  1) GUI 로 플레이 (마우스)
                  2) 콘솔 2인 대전 (한 컴퓨터에서 번갈아)
                  3) 콘솔 사람 vs 컴퓨터
                  4) 컴퓨터끼리 대전 관전
                  5) 엔진 동작 데모
                  q) 종료
                """);
        System.out.print("선택 > ");
        System.out.flush();

        String choice;
        try {
            choice = in.readLine();
        } catch (IOException e) {
            choice = null;
        }
        if (choice == null) {           // 입력이 없는 환경(파이프/IDE 등) → GUI 시도
            if (hasDisplay()) GeisterGui.launch();
            else System.out.println("입력을 읽을 수 없어 종료합니다.");
            return;
        }

        switch (choice.trim()) {
            case "1" -> GeisterGui.launch();
            case "2", "" -> new ConsoleGame(ConsoleGame.Mode.HUMAN_VS_HUMAN, in).run();
            case "3" -> new ConsoleGame(ConsoleGame.Mode.HUMAN_VS_AI, in).run();
            case "4" -> new ConsoleGame(ConsoleGame.Mode.AI_VS_AI, in).run();
            case "5" -> Demo.run();
            case "q", "Q" -> System.out.println("종료합니다.");
            default -> {
                System.out.println("1~5 중에서 선택하세요.");
                menu();
            }
        }
    }

    private static boolean hasDisplay() {
        return !GraphicsEnvironment.isHeadless();
    }

    private static void printUsage() {
        System.out.println("""
                사용법: java -cp out geister.Main [옵션]
                  --gui       GUI 로 플레이 (기본 추천)
                  --console   콘솔 2인 대전
                  --ai        콘솔 사람 vs 컴퓨터
                  --watch     컴퓨터끼리 대전 관전
                  --demo      엔진 동작 데모
                  (옵션 없이 실행하면 모드 선택 메뉴가 뜹니다)
                """);
    }
}
