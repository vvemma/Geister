package geister;

/**
 * 유령 말을 표현하는 불변 객체 (Java 17 record).
 *
 * <p><b>역할:</b></p>
 * <ul>
 *   <li>유령의 소유자(어느 플레이어인지)와 색상(파랑/빨강)을 저장</li>
 *   <li>위치 정보는 {@link Board}가 별도로 관리</li>
 * </ul>
 *
 * <p><b>설계 원칙:</b></p>
 * <ul>
 *   <li>불변 객체 - 생성 후 변경 불가</li>
 *   <li>위치 정보 분리 - 포획/이동 시에도 동일한 객체 사용 가능</li>
 *   <li>값 객체(Value Object) - equals/hashCode 자동 생성</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>{@link #owner()} - 유령 소유자로 색상 구분</li>
 *   <li>{@link #color()} - 유령 타입 표시 (상대에게는 숨김)</li>
 *   <li>{@link #toString()} - 디버그 표시 (예: B1=플레이어1의 파란 유령)</li>
 * </ul>
 *
 * @param owner 유령의 소유자
 * @param color 유령의 색상 (파랑/빨강)
 * @since Java 17
 */
public record Ghost(PlayerId owner, GhostColor color) {

    /**
     * 디버깅용 문자열 표현.
     * @return "B1" (플레이어1의 파란 유령), "R2" (플레이어2의 빨간 유령) 형식
     */
    @Override
    public String toString() {
        String c = (color == GhostColor.BLUE) ? "B" : "R";
        String p = (owner == PlayerId.PLAYER_ONE) ? "1" : "2";
        return c + p;
    }
}
