package geister;

/**
 * 보드 위의 위치를 나타내는 불변 객체 (Java 17 record).
 *
 * <p><b>좌표계:</b></p>
 * <ul>
 *   <li>0-indexed: (0,0)부터 (5,5)까지</li>
 *   <li>row: 세로 (0=맨 위, 5=맨 아래)</li>
 *   <li>col: 가로 (0=맨 왼쪽, 5=맨 오른쪽)</li>
 * </ul>
 *
 * <p><b>설계 원칙:</b></p>
 * <ul>
 *   <li>불변 객체 - 생성 후 변경 불가</li>
 *   <li>값 객체(Value Object) - equals/hashCode 자동 생성</li>
 *   <li>보드 밖 좌표도 표현 가능 (탈출 처리용)</li>
 * </ul>
 *
 * @param row 행 번호 (0-5)
 * @param col 열 번호 (0-5)
 * @since Java 17
 */
public record Position(int row, int col) {

    /** 보드 크기 (6x6). */
    public static final int BOARD_SIZE = 6;

    /**
     * 이 위치가 보드 안에 있는지 확인.
     * @return 보드 안이면 true, 밖이면 false
     */
    public boolean isOnBoard() {
        return row >= 0 && row < BOARD_SIZE && col >= 0 && col < BOARD_SIZE;
    }

    /**
     * 방향으로 한 칸 이동한 새 위치 반환.
     * @param d 이동 방향
     * @return 이동 후 위치 (보드 밖일 수도 있음)
     */
    public Position move(Direction d) {
        return new Position(row + d.deltaRow, col + d.deltaCol);
    }

    /**
     * 위치를 문자열로 표현.
     * @return "(row,col)" 형식
     */
    @Override
    public String toString() {
        return "(" + row + "," + col + ")";
    }
}
