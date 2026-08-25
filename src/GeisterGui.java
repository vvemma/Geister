package geister;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Swing 기반 가이스터 GUI. 마우스로 배치하고 이동한다.
 *
 * <p><b>흐름:</b> 모드 선택 → (플레이어별) 유령 배치 → 대국 → 결과 표시.</p>
 *
 * <p><b>조작:</b> 내 유령 클릭 → 초록색으로 표시된 칸 클릭. 탈출구(★)에 있는 파란 유령은
 * 오른쪽 "탈출하기" 버튼으로 보드 밖으로 나갈 수 있다.</p>
 *
 * @since Java 17
 */
public class GeisterGui extends JFrame {

    private static final Color COLOR_BLUE_GHOST = new Color(70, 120, 220);
    private static final Color COLOR_RED_GHOST = new Color(210, 70, 70);
    private static final Color COLOR_HIDDEN = new Color(120, 122, 135);
    private static final Color COLOR_EMPTY = new Color(245, 243, 236);
    private static final Color COLOR_ESCAPE = new Color(255, 238, 170);
    private static final Color COLOR_TARGET = new Color(150, 220, 150);
    private static final String[] COL_LABELS = {"A", "B", "C", "D", "E", "F"};

    private Game game = new Game();
    private final JButton[][] cells = new JButton[Board.SIZE][Board.SIZE];
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel scoreP1 = new JLabel();
    private final JLabel scoreP2 = new JLabel();
    private final JButton escapeButton = new JButton("탈출하기");
    private final JButton randomButton = new JButton("랜덤 배치");
    private final JButton confirmButton = new JButton("배치 완료");
    private final JCheckBox revealBox = new JCheckBox("상대 색 보기(연습)");

    private final Random rnd = new Random();

    private boolean vsAi = true;
    private SimpleAI ai = new SimpleAI(PlayerId.PLAYER_TWO);

    /** 배치 중인 플레이어 (SETUP 단계에서만 유효). */
    private PlayerId setupPlayer = PlayerId.PLAYER_ONE;
    /** 배치 중인 임시 배치 상태. */
    private Map<Position, GhostColor> pending = new HashMap<>();

    /** 색을 볼 수 있는 사람. null 이면 양쪽 모두 가림(핫싯 교대 순간). */
    private PlayerId viewer = PlayerId.PLAYER_ONE;
    private Position selected;
    private List<Move> selectedMoves = List.of();
    private boolean inputLocked;

    /** GUI 실행 진입점. */
    public static void launch() {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // 기본 룩앤필 사용
            }
            GeisterGui gui = new GeisterGui();
            gui.setVisible(true);
            gui.askMode();
        });
    }

    public GeisterGui() {
        super("가이스터 (Geister)");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        status.setFont(status.getFont().deriveFont(Font.BOLD, 16f));
        status.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        add(status, BorderLayout.NORTH);
        add(buildBoardPanel(), BorderLayout.CENTER);
        add(buildSidePanel(), BorderLayout.EAST);

        render();
        pack();
        setMinimumSize(new Dimension(700, 540));
        // 화면(특히 배율이 큰 디스플레이)을 넘지 않도록 크기 제한
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(getWidth(), screen.width - 60), Math.min(getHeight(), screen.height - 80));
        setLocationRelativeTo(null);
    }

    // ========== 화면 구성 ==========

    private JPanel buildBoardPanel() {
        JPanel panel = new JPanel(new GridLayout(Board.SIZE + 1, Board.SIZE + 1, 2, 2));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 10, 10, 4));
        panel.setPreferredSize(new Dimension(450, 450));

        panel.add(new JLabel(""));
        for (String label : COL_LABELS) {
            panel.add(centeredLabel(label));
        }
        for (int r = 0; r < Board.SIZE; r++) {
            panel.add(centeredLabel(String.valueOf(r + 1)));
            for (int c = 0; c < Board.SIZE; c++) {
                final Position pos = new Position(r, c);
                JButton cell = new JButton();
                cell.setFont(cell.getFont().deriveFont(Font.BOLD, 22f));
                cell.setFocusPainted(false);
                // 룩앤필이 배경을 직접 칠하지 못하게 해서 setBackground 색이 그대로 보이도록 한다
                cell.setContentAreaFilled(false);
                cell.setBorderPainted(true);
                cell.setOpaque(true);
                cell.addActionListener(e -> onCellClicked(pos));
                cells[r][c] = cell;
                panel.add(cell);
            }
        }
        return panel;
    }

    private JLabel centeredLabel(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        return label;
    }

    private JPanel buildSidePanel() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(4, 4, 10, 10));
        side.setPreferredSize(new Dimension(225, 450));

        side.add(sectionTitle("점수"));
        side.add(scoreP1);
        side.add(scoreP2);
        side.add(Box.createVerticalStrut(12));

        side.add(sectionTitle("조작"));
        randomButton.addActionListener(e -> randomizePending());
        confirmButton.addActionListener(e -> confirmSetup());
        escapeButton.addActionListener(e -> doEscape());
        revealBox.addActionListener(e -> render());
        JButton newGame = new JButton("새 게임");
        newGame.addActionListener(e -> askMode());
        JButton help = new JButton("규칙 보기");
        help.addActionListener(e -> showRules());
        for (JButton b : new JButton[]{randomButton, confirmButton, escapeButton, newGame, help}) {
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(210, 34));
            side.add(b);
            side.add(Box.createVerticalStrut(4));
        }
        revealBox.setAlignmentX(LEFT_ALIGNMENT);
        side.add(revealBox);

        side.add(Box.createVerticalGlue());
        JLabel legend = new JLabel("<html><br>★ = 탈출구<br>B = 파란 유령(탈출용)<br>"
                + "R = 빨간 유령(미끼)<br>? = 색이 숨겨진 상대 유령<br>"
                + "초록 칸 = 이동 가능</html>");
        legend.setAlignmentX(LEFT_ALIGNMENT);
        side.add(legend);
        return side;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(6, 0, 4, 0));
        return label;
    }

    // ========== 게임 시작 / 세팅 ==========

    /** 모드를 물어보고 새 게임을 시작한다. */
    private void askMode() {
        Object[] options = {"컴퓨터와 대전", "2인 대전(핫싯)", "취소"};
        int choice = JOptionPane.showOptionDialog(this, "대전 모드를 선택하세요.", "새 게임",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
            if (game.getPhase() == GamePhase.SETUP && pending.isEmpty()) startNewGame(true);
            return;
        }
        startNewGame(choice == 0);
    }

    private void startNewGame(boolean vsAi) {
        this.vsAi = vsAi;
        this.ai = new SimpleAI(PlayerId.PLAYER_TWO);
        this.game = new Game();
        this.setupPlayer = PlayerId.PLAYER_ONE;
        this.selected = null;
        this.selectedMoves = List.of();
        this.inputLocked = false;
        this.viewer = PlayerId.PLAYER_ONE;
        beginSetupFor(PlayerId.PLAYER_ONE);
    }

    private void beginSetupFor(PlayerId player) {
        setupPlayer = player;
        viewer = player;
        pending = new HashMap<>();
        for (Position p : Game.setupZone(player)) {
            pending.put(p, GhostColor.RED); // 기본은 전부 빨강, 클릭해서 파랑 4개를 고른다
        }
        render();
    }

    private void randomizePending() {
        if (game.getPhase() != GamePhase.SETUP) return;
        List<Position> zone = new ArrayList<>(Game.setupZone(setupPlayer));
        Collections.shuffle(zone, rnd);
        pending = new HashMap<>();
        for (int i = 0; i < zone.size(); i++) {
            pending.put(zone.get(i), i < Game.GHOSTS_PER_COLOR ? GhostColor.BLUE : GhostColor.RED);
        }
        render();
    }

    private void confirmSetup() {
        if (game.getPhase() != GamePhase.SETUP) return;
        long blue = pending.values().stream().filter(c -> c == GhostColor.BLUE).count();
        if (blue != Game.GHOSTS_PER_COLOR) {
            JOptionPane.showMessageDialog(this,
                    "파란 유령을 정확히 " + Game.GHOSTS_PER_COLOR + "개 골라야 합니다. (현재 " + blue + "개)",
                    "배치 오류", JOptionPane.WARNING_MESSAGE);
            return;
        }
        game.setupPlayer(setupPlayer, pending);
        pending = new HashMap<>();

        if (game.getPhase() == GamePhase.SETUP) {
            PlayerId next = setupPlayer.opponent();
            if (vsAi && next == PlayerId.PLAYER_TWO) {
                game.setupPlayer(next, randomPlacement(next));
            } else {
                JOptionPane.showMessageDialog(this, name(next) + " 의 배치 차례입니다.\n"
                        + "상대가 보지 않을 때 확인을 누르세요.");
                beginSetupFor(next);
                return;
            }
        }
        startPlaying();
    }

    private Map<Position, GhostColor> randomPlacement(PlayerId player) {
        List<Position> zone = new ArrayList<>(Game.setupZone(player));
        Collections.shuffle(zone, rnd);
        Map<Position, GhostColor> placement = new HashMap<>();
        for (int i = 0; i < zone.size(); i++) {
            placement.put(zone.get(i), i < Game.GHOSTS_PER_COLOR ? GhostColor.BLUE : GhostColor.RED);
        }
        return placement;
    }

    private void startPlaying() {
        selected = null;
        selectedMoves = List.of();
        viewer = game.getCurrentPlayer();
        render();
    }

    // ========== 대국 ==========

    private void onCellClicked(Position pos) {
        if (game.getPhase() == GamePhase.SETUP) {
            if (!pending.containsKey(pos)) return;
            pending.put(pos, pending.get(pos) == GhostColor.BLUE ? GhostColor.RED : GhostColor.BLUE);
            render();
            return;
        }
        if (game.getPhase() != GamePhase.PLAYING || inputLocked) return;

        // 이동 대상 클릭
        for (Move move : selectedMoves) {
            if (move.to().equals(pos)) {
                applyMove(move);
                return;
            }
        }
        // 내 유령 선택 / 선택 해제
        Ghost ghost = game.getBoard().get(pos);
        if (ghost != null && ghost.owner() == game.getCurrentPlayer()) {
            selected = pos.equals(selected) ? null : pos;
        } else {
            selected = null;
        }
        refreshSelectedMoves();
        render();
    }

    private void refreshSelectedMoves() {
        if (selected == null) {
            selectedMoves = List.of();
            return;
        }
        List<Move> moves = new ArrayList<>();
        for (Move m : game.legalMoves()) {
            if (m.from().equals(selected)) moves.add(m);
        }
        selectedMoves = moves;
    }

    private void doEscape() {
        for (Move move : selectedMoves) {
            if (!move.to().isOnBoard()) {
                applyMove(move);
                return;
            }
        }
    }

    private void applyMove(Move move) {
        game.makeMove(move);
        selected = null;
        selectedMoves = List.of();
        render();

        if (game.getPhase() == GamePhase.FINISHED) {
            showResult();
            return;
        }
        if (game.legalMoves().isEmpty()) {
            JOptionPane.showMessageDialog(this, name(game.getCurrentPlayer())
                    + " 는 둘 수 있는 수가 없습니다. 무승부입니다.", "게임 종료", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (vsAi && game.getCurrentPlayer() == PlayerId.PLAYER_TWO) {
            inputLocked = true;
            status.setText("컴퓨터가 생각 중...");
            Timer timer = new Timer(550, e -> aiMove());
            timer.setRepeats(false);
            timer.start();
        } else if (!vsAi) {
            handOver();
        }
    }

    private void aiMove() {
        inputLocked = false;
        if (game.getPhase() != GamePhase.PLAYING) return;
        if (game.legalMoves().isEmpty()) {
            JOptionPane.showMessageDialog(this, "컴퓨터가 둘 수 있는 수가 없습니다. 무승부.");
            return;
        }
        Move move = ai.chooseMove(game);
        game.makeMove(move);
        render();
        if (game.getPhase() == GamePhase.FINISHED) showResult();
    }

    /** 핫싯 모드에서 화면을 가리고 다음 플레이어에게 넘긴다. */
    private void handOver() {
        viewer = null;
        render();
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, name(game.getCurrentPlayer()) + " 차례입니다.\n"
                    + "상대가 보지 않을 때 확인을 누르세요.");
            viewer = game.getCurrentPlayer();
            render();
        });
    }

    private void showResult() {
        viewer = null;
        revealBox.setSelected(true);
        render();
        String message = switch (game.getWinCondition()) {
            case ESCAPE -> name(game.getWinner()) + " 승리!\n파란 유령이 탈출에 성공했습니다!";
            case CAPTURE_ALL_BLUE -> name(game.getWinner()) + " 승리!\n상대의 파란 유령 4개를 모두 잡았습니다!";
            case OPPONENT_CAPTURED_ALL_RED -> name(game.getWinner()) + " 승리!\n상대가 빨간 유령 4개를 모두 잡아 패배했습니다!";
            case DRAW -> "무승부!\n" + Game.MAX_MOVES_WITHOUT_PROGRESS + "수 동안 포획도 탈출도 없었습니다.";
        };
        int again = JOptionPane.showConfirmDialog(this, message + "\n\n한 판 더 할까요?",
                "게임 종료", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
        if (again == JOptionPane.YES_OPTION) askMode();
    }

    private void showRules() {
        JOptionPane.showMessageDialog(this, """
                [가이스터 규칙]
                · 각자 파란 유령 4개, 빨간 유령 4개로 시작합니다.
                · 상대 유령의 색은 보이지 않습니다 (?).
                · 한 턴에 유령 하나를 상하좌우 한 칸 움직입니다.
                · 상대 유령이 있는 칸으로 가면 잡습니다.

                [승리 조건]
                1) 내 파란 유령이 ★(상대 진영 모서리)에서 보드 밖으로 탈출
                2) 상대의 파란 유령 4개를 모두 잡음
                3) 상대가 내 빨간 유령 4개를 모두 잡음 (빨강을 다 잡으면 진다!)

                [조작]
                내 유령 클릭 → 초록 칸 클릭. 탈출은 오른쪽 '탈출하기' 버튼.
                """, "규칙", JOptionPane.INFORMATION_MESSAGE);
    }

    // ========== 렌더링 ==========

    private void render() {
        boolean setup = game.getPhase() == GamePhase.SETUP;
        boolean reveal = revealBox.isSelected() || game.getPhase() == GamePhase.FINISHED;

        randomButton.setEnabled(setup);
        confirmButton.setEnabled(setup);
        escapeButton.setEnabled(!setup && selectedMoves.stream().anyMatch(m -> !m.to().isOnBoard()));

        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Position pos = new Position(r, c);
                JButton cell = cells[r][c];
                cell.setBorder(BorderFactory.createLineBorder(new Color(200, 198, 190), 1));
                cell.setForeground(Color.WHITE);

                if (setup) {
                    GhostColor color = pending.get(pos);
                    if (color != null) {
                        cell.setText(color == GhostColor.BLUE ? "B" : "R");
                        cell.setBackground(color == GhostColor.BLUE ? COLOR_BLUE_GHOST : COLOR_RED_GHOST);
                    } else {
                        cell.setText(isEscapeCorner(pos) ? "★" : "");
                        cell.setForeground(new Color(150, 120, 40));
                        cell.setBackground(isEscapeCorner(pos) ? COLOR_ESCAPE : COLOR_EMPTY);
                    }
                    continue;
                }

                Ghost ghost = game.getBoard().get(pos);
                boolean isTarget = selectedMoves.stream().anyMatch(m -> m.to().equals(pos));
                if (ghost == null) {
                    cell.setText(isEscapeCorner(pos) ? "★" : "");
                    cell.setForeground(new Color(150, 120, 40));
                    cell.setBackground(isTarget ? COLOR_TARGET : (isEscapeCorner(pos) ? COLOR_ESCAPE : COLOR_EMPTY));
                } else {
                    boolean mine = (viewer != null && ghost.owner() == viewer);
                    if (mine || reveal) {
                        cell.setText(ghost.color() == GhostColor.BLUE ? "B" : "R");
                        cell.setBackground(ghost.color() == GhostColor.BLUE ? COLOR_BLUE_GHOST : COLOR_RED_GHOST);
                    } else {
                        cell.setText("?");
                        cell.setBackground(COLOR_HIDDEN);
                    }
                    if (isTarget) {
                        cell.setBorder(BorderFactory.createLineBorder(new Color(30, 140, 30), 4));
                    }
                    // 소유자 구분: P1 은 검은 테두리, P2 는 흰 테두리
                    if (!isTarget) {
                        cell.setBorder(BorderFactory.createLineBorder(
                                ghost.owner() == PlayerId.PLAYER_ONE ? new Color(30, 30, 30) : new Color(240, 240, 240), 3));
                    }
                }
                if (pos.equals(selected)) {
                    cell.setBorder(BorderFactory.createLineBorder(new Color(255, 160, 0), 4));
                }
            }
        }

        scoreP1.setText(scoreText(PlayerId.PLAYER_ONE));
        scoreP2.setText(scoreText(PlayerId.PLAYER_TWO));
        status.setText(statusText());
        repaint();
    }

    private String scoreText(PlayerId id) {
        Player p = game.getPlayer(id);
        return name(id) + " — 잡음: 파랑 " + p.getCapturedBlueCount() + " / 빨강 " + p.getCapturedRedCount();
    }

    private String statusText() {
        if (game.getPhase() == GamePhase.SETUP) {
            long blue = pending.values().stream().filter(c -> c == GhostColor.BLUE).count();
            return name(setupPlayer) + " 배치 중 — 칸을 클릭해 파란 유령 4개를 고르세요 (현재 "
                    + blue + "/" + Game.GHOSTS_PER_COLOR + ")";
        }
        if (game.getPhase() == GamePhase.FINISHED) {
            return (game.getWinCondition() == WinCondition.DRAW) ? "무승부!" : name(game.getWinner()) + " 승리!";
        }
        String turn = name(game.getCurrentPlayer()) + " 차례";
        if (viewer == null) return "화면 가림 — 확인을 누르세요";
        if (selected != null) return turn + " — " + label(selected) + " 선택됨. 초록 칸을 클릭하세요.";
        return turn + " — 움직일 유령을 클릭하세요.";
    }

    private String name(PlayerId id) {
        if (id == null) return "";
        String base = (id == PlayerId.PLAYER_ONE) ? "P1(아래)" : "P2(위)";
        return (vsAi && id == PlayerId.PLAYER_TWO) ? "컴퓨터" : base;
    }

    private static String label(Position p) {
        return COL_LABELS[p.col()] + (p.row() + 1);
    }

    private static boolean isEscapeCorner(Position p) {
        return (p.row() == 0 || p.row() == Board.SIZE - 1)
                && (p.col() == 0 || p.col() == Board.SIZE - 1);
    }
}
