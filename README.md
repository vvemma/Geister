# 가이스터 (Geister)

6x6 보드에서 상대 유령의 색을 모른 채 겨루는 심리 보드게임. Java 17+ / Swing.

## 실행

```bat
run.bat            :: 모드 선택 메뉴
run.bat --gui      :: GUI 로 바로 시작
run.bat --ai       :: 콘솔에서 컴퓨터와 대전
```

Git Bash / macOS / Linux 는 `./run.sh` (같은 옵션 사용).

수동 실행:

```bash
javac -encoding UTF-8 -d out/classes src/*.java
java -cp out/classes geister.Main [--gui|--console|--ai|--watch|--demo]
```

IntelliJ 에서는 `geister.Main` 을 실행하면 모드 선택 메뉴가 뜬다.

| 옵션 | 설명 |
|------|------|
| (없음) | 모드 선택 메뉴 |
| `--gui` | Swing GUI (마우스 조작) |
| `--console` | 콘솔 2인 대전 (핫싯) |
| `--ai` | 콘솔 사람 vs 컴퓨터 |
| `--watch` | 컴퓨터끼리 대전 관전 |
| `--demo` | 엔진 동작 데모 (고정 시나리오) |

## 규칙

- 각자 파란 유령 4개, 빨간 유령 4개를 자기 진영 8칸(가로 4 x 세로 2)에 배치한다.
- **상대 유령의 색은 보이지 않는다** (`?` 로 표시).
- 한 턴에 유령 하나를 상하좌우 한 칸 움직인다. 상대 유령이 있는 칸으로 가면 잡는다.
- 승리 조건 (셋 중 하나)
  1. **탈출**: 내 파란 유령이 상대 진영 끝 모서리(★)에서 보드 밖으로 나감
  2. **포획**: 상대의 파란 유령 4개를 모두 잡음
  3. **역심리**: 상대가 내 빨간 유령 4개를 모두 잡음 (빨강을 다 잡으면 진다)
- P1 은 아래쪽(5~6행)에서 시작해 위쪽 모서리(A1/F1)로, P2 는 위쪽(1~2행)에서 시작해 아래쪽 모서리(A6/F6)로 탈출한다.
- 포획도 탈출도 없이 120수가 지나면 무승부 (`Game.MAX_MOVES_WITHOUT_PROGRESS`).

## 조작

**GUI** — 배치 단계에서 내 진영 칸을 클릭해 파란 유령 4개를 고르고 `배치 완료`.
대국 중에는 내 유령 클릭 → 초록색 칸 클릭. 탈출구에 있는 파란 유령은 `탈출하기` 버튼으로 내보낸다.

**콘솔** — `<칸> <방향>` 형식으로 입력한다. 예: `B5 U`, `e2 down`, `C4 왼쪽`

| 명령 | 설명 |
|------|------|
| `board` / `b` | 보드 다시 보기 |
| `moves` / `m` | 지금 둘 수 있는 수 목록 |
| `reveal` | 상대 유령 색 표시 토글 (연습용) |
| `help` / `h` | 도움말 |
| `q` | 종료 |

## 구조

| 파일 | 역할 |
|------|------|
| `Game` | 규칙 엔진 — 세팅/이동 검증/포획/승리 판정 |
| `Board` | 6x6 격자 상태 (순수 데이터) |
| `Player` | 플레이어별 포획/탈출 기록 |
| `Position` `Move` `Direction` `Ghost` | 값 타입 (record/enum) |
| `GamePhase` `WinCondition` `PlayerId` `GhostColor` | 상태 enum |
| `ConsoleGame` | 콘솔 UI (핫싯 / vs AI / 관전) |
| `GeisterGui` | Swing GUI |
| `SimpleAI` | 휴리스틱 컴퓨터 플레이어 |
| `Main` | 런처 |
| `Demo` | 엔진 동작 데모 시나리오 |

UI 는 `Game` 의 공개 API(`legalMoves()`, `validateMove()`, `makeMove()`, `getBoard()`)만 사용한다.
`SimpleAI` 는 사람과 같은 정보만 보도록 자기 유령의 색만 조회한다.
