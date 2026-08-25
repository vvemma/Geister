package geister;

/**
 * 플레이어 식별자.
 *
 * <p><b>게임 규칙:</b></p>
 * <ul>
 *   <li>PLAYER_ONE: 아래쪽(row 4-5)에서 시작, 위쪽으로 공격</li>
 *   <li>PLAYER_TWO: 위쪽(row 0-1)에서 시작, 아래쪽으로 공격</li>
 * </ul>
 *
 * <p><b>GUI 연결 시:</b></p>
 * <ul>
 *   <li>플레이어별 색상/UI 영역 구분</li>
 *   <li>{@link #opponent()}로 상대 식별</li>
 * </ul>
 *
 * @since Java 17
 */
public enum PlayerId {
    /** 플레이어 1 (아래쪽 시작). */
    PLAYER_ONE,
    /** 플레이어 2 (위쪽 시작). */
    PLAYER_TWO;

    /**
     * 상대 플레이어 반환.
     * @return 상대 플레이어 ID
     */
    public PlayerId opponent() {
        return this == PLAYER_ONE ? PLAYER_TWO : PLAYER_ONE;
    }
}
