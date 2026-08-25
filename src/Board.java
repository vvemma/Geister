package geister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 6x6 격자 보드. 각 칸에 유령이 있거나 비어있음(null).
 *
 * <p><b>역할:</b></p>
 * <ul>
 *   <li>유령들의 위치 정보만 관리 (순수 데이터 저장소)</li>
 *   <li>게임 규칙(이동, 포획, 승리)은 {@link Game}이 담당</li>
 * </ul>
 *
 * <p><b>캡슐화:</b></p>
 * <ul>
 *   <li>내부 grid 배열은 외부에 노출되지 않음</li>
 *   <li>모든 접근은 Position 객체를 통해서만 가능</li>
 *   <li>불변 컬렉션 반환으로 외부 수정 방지</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>{@link #get(Position)} - 특정 위치의 유령 조회</li>
 *   <li>{@link #allGhosts()} - 전체 보드 상태 표시</li>
 *   <li>{@link #findGhostsOf(PlayerId)} - 플레이어별 유령 위치 표시</li>
 * </ul>
 *
 * @since Java 17
 */
public class Board {

    /** 보드 크기 (6x6 격자). */
    public static final int SIZE = 6;

    /** 내부 격자. 각 칸은 Ghost 또는 null. */
    private final Ghost[][] grid = new Ghost[SIZE][SIZE];

    /**
     * 특정 위치의 유령 반환.
     * @param pos 조회할 위치
     * @return 해당 위치의 유령 (없으면 null, 보드 밖이면 null)
     */
    public Ghost get(Position pos) {
        if (!pos.isOnBoard()) return null;
        return grid[pos.row()][pos.col()];
    }

    /**
     * 특정 위치에 유령 배치.
     * @param pos 배치할 위치
     * @param ghost 배치할 유령
     * @throws IllegalArgumentException 보드 밖 위치일 경우
     */
    public void set(Position pos, Ghost ghost) {
        if (!pos.isOnBoard()) {
            throw new IllegalArgumentException("보드 밖에 set 시도: " + pos);
        }
        grid[pos.row()][pos.col()] = ghost;
    }

    /**
     * 특정 위치의 유령 제거.
     * @param pos 제거할 위치
     * @return 제거된 유령 (비어있었으면 null)
     */
    public Ghost remove(Position pos) {
        Ghost g = get(pos);
        if (g != null) {
            grid[pos.row()][pos.col()] = null;
        }
        return g;
    }

    /**
     * 특정 위치가 비어있는지 확인.
     * @param pos 확인할 위치
     * @return 비어있으면 true
     */
    public boolean isEmpty(Position pos) {
        return get(pos) == null;
    }

    /**
     * 보드 위의 모든 유령 위치 반환.
     * @return 위치 → 유령 맵 (새 맵이므로 수정해도 보드에 영향 없음)
     */
    public Map<Position, Ghost> allGhosts() {
        Map<Position, Ghost> result = new HashMap<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c] != null) {
                    result.put(new Position(r, c), grid[r][c]);
                }
            }
        }
        return result;
    }

    /**
     * 특정 플레이어의 유령들이 있는 위치 목록.
     * @param owner 조회할 플레이어 ID
     * @return 유령 위치 리스트 (새 리스트이므로 수정해도 보드에 영향 없음)
     */
    public List<Position> findGhostsOf(PlayerId owner) {
        List<Position> result = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Ghost g = grid[r][c];
                if (g != null && g.owner() == owner) {
                    result.add(new Position(r, c));
                }
            }
        }
        return result;
    }
}
