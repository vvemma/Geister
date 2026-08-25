package geister;

/**
 * 게임의 현재 단계를 나타내는 상태.
 *
 * <p><b>게임 흐름:</b></p>
 * <ol>
 *   <li><b>SETUP</b>: 양쪽 플레이어가 각자 유령 8개를 배치
 *     <ul>
 *       <li>파란 유령 4개 + 빨간 유령 4개</li>
 *       <li>상대에게는 색상이 보이지 않음</li>
 *     </ul>
 *   </li>
 *   <li><b>PLAYING</b>: 번갈아 가며 유령을 이동
 *     <ul>
 *       <li>한 턴에 한 칸씩 이동 (상하좌우)</li>
 *       <li>승리 조건 달성 시 FINISHED로 전환</li>
 *     </ul>
 *   </li>
 *   <li><b>FINISHED</b>: 승부 결정
 *     <ul>
 *       <li>{@link Game#getWinner()}로 승자 확인</li>
 *       <li>{@link Game#getWinCondition()}로 승리 사유 확인</li>
 *     </ul>
 *   </li>
 * </ol>
 *
 * @since Java 17
 */
public enum GamePhase {
    /** 세팅 단계 - 유령 배치. */
    SETUP,
    /** 진행 단계 - 번갈아 이동. */
    PLAYING,
    /** 종료 단계 - 승부 결정. */
    FINISHED
}
