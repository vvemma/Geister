package geister;

/**
 * 한 번의 이동을 표현하는 불변 객체 (Java 17 record).
 *
 * <p><b>구성:</b></p>
 * <ul>
 *   <li>from: 출발 위치</li>
 *   <li>direction: 이동 방향</li>
 *   <li>to(): 도착 위치 (계산됨)</li>
 * </ul>
 *
 * <p><b>설계 원칙:</b></p>
 * <ul>
 *   <li>불변 객체 - 생성 후 변경 불가</li>
 *   <li>도착 위치는 매번 계산 (보드 밖일 수도 있음 → 탈출 시도)</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>사용자 입력(클릭/드래그/키보드)을 Move 객체로 변환</li>
 *   <li>{@link Game#validateMove(Move)}로 합법성 검증</li>
 *   <li>{@link Game#makeMove(Move)}로 이동 실행</li>
 * </ul>
 *
 * @param from 출발 위치
 * @param direction 이동 방향
 * @since Java 17
 */
public record Move(Position from, Direction direction) {

    /**
     * 도착 위치 계산.
     * @return 이동 후 위치 (보드 밖일 수 있음 → 탈출 시도로 해석)
     */
    public Position to() {
        return from.move(direction);
    }
}
