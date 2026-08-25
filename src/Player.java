package geister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 플레이어 클래스. 각 플레이어의 상태를 캡슐화.
 *
 * <p><b>역할:</b></p>
 * <ul>
 *   <li>자신이 포획한 (상대의) 유령 관리</li>
 *   <li>자신이 탈출시킨 (자기의) 유령 관리</li>
 *   <li>플레이어별 통계 제공 (승리 조건 판정용)</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>{@link #getId()} - 플레이어 식별</li>
 *   <li>{@link #getCapturedGhosts()} - 포획한 유령 표시</li>
 *   <li>{@link #getEscapedGhosts()} - 탈출시킨 유령 표시</li>
 *   <li>{@link #getCapturedBlueCount()}, {@link #getCapturedRedCount()} - 승리 조건 표시</li>
 * </ul>
 *
 * @since Java 17
 */
public class Player {

    private final PlayerId id;

    /** 이 플레이어가 포획한 (상대의) 유령들. */
    private final List<Ghost> capturedGhosts = new ArrayList<>();

    /** 이 플레이어가 탈출시킨 (자기의) 유령들. */
    private final List<Ghost> escapedGhosts = new ArrayList<>();

    /**
     * 새 플레이어 생성.
     * @param id 플레이어 식별자
     */
    public Player(PlayerId id) {
        this.id = id;
    }

    /**
     * 플레이어 ID 반환.
     * @return 플레이어 식별자
     */
    public PlayerId getId() {
        return id;
    }

    /**
     * 상대 유령을 포획했을 때 호출.
     * @param ghost 포획한 유령
     */
    void addCapturedGhost(Ghost ghost) {
        if (ghost.owner() == this.id) {
            throw new IllegalArgumentException("자기 유령은 포획할 수 없습니다.");
        }
        capturedGhosts.add(ghost);
    }

    /**
     * 자기 유령을 탈출시켰을 때 호출.
     * @param ghost 탈출시킨 유령
     */
    void addEscapedGhost(Ghost ghost) {
        if (ghost.owner() != this.id) {
            throw new IllegalArgumentException("다른 플레이어의 유령을 탈출시킬 수 없습니다.");
        }
        if (ghost.color() != GhostColor.BLUE) {
            throw new IllegalArgumentException("파란 유령만 탈출할 수 있습니다.");
        }
        escapedGhosts.add(ghost);
    }

    /**
     * 포획한 유령 목록 반환 (읽기 전용).
     * @return 포획한 유령들의 불변 리스트
     */
    public List<Ghost> getCapturedGhosts() {
        return Collections.unmodifiableList(capturedGhosts);
    }

    /**
     * 탈출시킨 유령 목록 반환 (읽기 전용).
     * @return 탈출시킨 유령들의 불변 리스트
     */
    public List<Ghost> getEscapedGhosts() {
        return Collections.unmodifiableList(escapedGhosts);
    }

    /**
     * 포획한 파란 유령 개수.
     * @return 파란 유령 포획 수 (승리 조건: 4개)
     */
    public long getCapturedBlueCount() {
        return capturedGhosts.stream()
                .filter(g -> g.color() == GhostColor.BLUE)
                .count();
    }

    /**
     * 포획한 빨간 유령 개수.
     * @return 빨간 유령 포획 수 (패배 조건: 4개)
     */
    public long getCapturedRedCount() {
        return capturedGhosts.stream()
                .filter(g -> g.color() == GhostColor.RED)
                .count();
    }

    /**
     * 탈출시킨 유령 개수.
     * @return 탈출 성공한 유령 수
     */
    public int getEscapedCount() {
        return escapedGhosts.size();
    }

    /**
     * 상대 플레이어 ID 반환.
     * @return 상대 플레이어 식별자
     */
    public PlayerId getOpponentId() {
        return id.opponent();
    }

    @Override
    public String toString() {
        return "Player{" +
                "id=" + id +
                ", captured=" + capturedGhosts.size() +
                " (B:" + getCapturedBlueCount() + ", R:" + getCapturedRedCount() + ")" +
                ", escaped=" + escapedGhosts.size() +
                '}';
    }
}
