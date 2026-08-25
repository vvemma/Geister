package geister;

/**
 * 게임 승리/패배 조건.
 *
 * <p><b>승리 방법 (3가지):</b></p>
 * <ol>
 *   <li><b>ESCAPE (탈출 승리)</b>:
 *     <ul>
 *       <li>내 파란 유령 1개가 상대 진영 끝 탈출구로 보드 밖 이동</li>
 *       <li>즉시 승리 (가장 확실한 승리 방법)</li>
 *     </ul>
 *   </li>
 *   <li><b>CAPTURE_ALL_BLUE (포획 승리)</b>:
 *     <ul>
 *       <li>상대의 파란 유령 4개를 모두 포획</li>
 *       <li>상대의 탈출 가능성 완전 차단</li>
 *     </ul>
 *   </li>
 *   <li><b>OPPONENT_CAPTURED_ALL_RED (역심리 승리)</b>:
 *     <ul>
 *       <li>상대가 내 빨간 유령 4개를 모두 포획</li>
 *       <li>역설적 승리 - 상대의 잘못된 판단 이용</li>
 *       <li>주의: 이 조건 발동 시 <b>상대가 승리</b>한 것이 아니라 <b>내가 승리</b></li>
 *     </ul>
 *   </li>
 * </ol>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>게임 종료 화면에서 승리 사유 표시</li>
 *   <li>{@link Game#getWinner()}와 함께 사용</li>
 * </ul>
 *
 * @since Java 17
 */
public enum WinCondition {
    /** 탈출 승리 - 파란 유령이 탈출구로 나감. */
    ESCAPE,
    /** 포획 승리 - 상대의 파란 유령 4개 모두 포획. */
    CAPTURE_ALL_BLUE,
    /** 역심리 승리 - 상대가 내 빨간 유령 4개 모두 포획 (상대 패배). */
    OPPONENT_CAPTURED_ALL_RED,
    /**
     * 무승부 - 오랫동안 포획/탈출이 없어 게임이 진행되지 않음
     * ({@link Game#MAX_MOVES_WITHOUT_PROGRESS} 수 초과). 이때 {@link Game#getWinner()} 는 null.
     */
    DRAW
}
