package geister;

/**
 * 유령의 이동 방향 (상하좌우만 가능, 대각선 없음).
 *
 * <p><b>좌표계:</b></p>
 * <ul>
 *   <li>UP: row 감소 (위로)</li>
 *   <li>DOWN: row 증가 (아래로)</li>
 *   <li>LEFT: col 감소 (왼쪽으로)</li>
 *   <li>RIGHT: col 증가 (오른쪽으로)</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>키보드 방향키 또는 마우스 드래그와 매핑</li>
 *   <li>{@link Position#move(Direction)}와 함께 사용</li>
 * </ul>
 *
 * @since Java 17
 */
public enum Direction {
    /** 위로 (row 감소). */
    UP(-1, 0),
    /** 아래로 (row 증가). */
    DOWN(1, 0),
    /** 왼쪽으로 (col 감소). */
    LEFT(0, -1),
    /** 오른쪽으로 (col 증가). */
    RIGHT(0, 1);

    /** 행 증감량. */
    public final int deltaRow;
    /** 열 증감량. */
    public final int deltaCol;

    /**
     * 방향 생성자.
     * @param deltaRow 행 변화량
     * @param deltaCol 열 변화량
     */
    Direction(int deltaRow, int deltaCol) {
        this.deltaRow = deltaRow;
        this.deltaCol = deltaCol;
    }
}
