# 🎮 개인 프로젝트: 게시판 + 미니게임

![Java](https://img.shields.io/badge/Java_21-007396?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis_4.0-B22222?style=flat-square)
![Oracle](https://img.shields.io/badge/Oracle_XE-F80000?style=flat-square&logo=oracle&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=flat-square&logo=thymeleaf&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?style=flat-square&logo=javascript&logoColor=black)

| 항목 | 내용 |
|---|---|
| 기간 | 2026.00.00 ~ 2026.00.00 |
| 인원 | 1명 (개인 프로젝트) |
| 문서 | [노션 바로가기](노션_공개_링크) |

<br>

## 📌 목차
1. [주요 기능](#-주요-기능)
2. [기술 스택](#-기술-스택)
3. [화면](#-화면)
4. [ERD](#-erd)
5. [프로젝트 구조](#-프로젝트-구조)
6. [URL · API](#-url--api)
7. [트러블 슈팅](#-트러블-슈팅)
8. [실행 방법](#-실행-방법)

<br>

## ✨ 주요 기능
| 분류 | 기능 |
|---|---|
| 회원 | 회원가입 (아이디 중복 확인), 로그인 / 로그아웃 (세션) |
| 게시판 | 글 CRUD, 제목·작성자 검색, 페이징, 조회수 |
| 좋아요 · 댓글 | 새로고침 없이 처리 (AJAX, Fetch API) |
| 메인 | 🔥 **화제의 글** (최근 6시간 조회 1위), 최신 글, 인기 글, 게임 랭킹 자동 전환 |
| 미니게임 | 숫자 맞추기 · 반응속도 테스트 · 테트리스 · 점프 러너, 기록 저장 (AJAX) |
| 랭킹 | 게임별 회원 최고 기록 순위, 동점이면 먼저 달성한 순 |
| 마이페이지 | 내 정보, 내 글·댓글·좋아요, 게임별 최고 기록과 내 순위 |

### 미니게임
| 게임 | 규칙 | 기록 |
|---|---|---|
| 🔢 숫자 맞추기 | 1~100 사이 숫자를 UP / DOWN 힌트로 맞히기 | 시도 횟수 (적을수록 ↑) |
| ⚡ 반응속도 테스트 | 화면이 초록색으로 바뀌면 클릭, 5회 평균 | ms (낮을수록 ↑) |
| 🧱 테트리스 | 홀드 · 다음 블록 · 레벨 | 점수 (높을수록 ↑) |
| 🏃 점프 러너 | 상자는 점프, 드론은 숙여서 피하기. 계속 빨라짐 | 거리 m (높을수록 ↑) |

<br>

## 🛠 기술 스택
| 구분 | 기술 |
|---|---|
| Backend | Java 21, Spring Boot 4.0, MyBatis 4.0, Lombok |
| Frontend | Thymeleaf, HTML/CSS, JavaScript (Canvas, Fetch API) |
| Database | Oracle XE |
| Tool | Eclipse (STS), Gradle, Git |

<br>

## 🖥 화면
| 메인 | 게시글 상세 |
|---|---|
| ![메인](docs/main.png) | ![상세](docs/detail.png) |
| **미니게임** | **랭킹** |
| ![게임](docs/game.png) | ![랭킹](docs/rank.png) |

<br>

## 🗂 ERD
```mermaid
erDiagram
    MEMBER ||--o{ BOARD : "작성"
    MEMBER ||--o{ BOARD_COMMENT : "댓글 작성"
    MEMBER ||--o{ BOARD_LIKE : "좋아요"
    MEMBER ||--o{ MINIGAME_SCORE : "기록"
    BOARD ||--o{ BOARD_COMMENT : "댓글"
    BOARD ||--o{ BOARD_LIKE : "좋아요"

    MEMBER {
        NUMBER MEMBER_ID PK
        VARCHAR2 MEMBER_LOGINID
        VARCHAR2 MEMBER_NAME
        VARCHAR2 MEMBER_EMAIL
        VARCHAR2 MEMBER_PWD
        VARCHAR2 MEMBER_PHONE "NULL 허용"
    }
    BOARD {
        NUMBER BOARD_ID PK
        VARCHAR2 BOARD_TITLE
        VARCHAR2 BOARD_CONTENT
        NUMBER BOARD_HIT "DEFAULT 0"
        DATE BOARD_DATE "DEFAULT SYSDATE"
        NUMBER MEMBER_ID FK "작성자"
    }
    BOARD_COMMENT {
        NUMBER COMMENT_ID PK
        VARCHAR2 COMMENT_CONTENT
        DATE COMMENT_DATE "DEFAULT SYSDATE"
        NUMBER BOARD_ID FK
        NUMBER MEMBER_ID FK "댓글 작성자"
    }
    BOARD_LIKE {
        NUMBER LIKE_ID PK
        NUMBER BOARD_ID FK
        NUMBER MEMBER_ID FK "누른 회원"
        DATE LIKE_DATE
    }
    MINIGAME_SCORE {
        NUMBER SCORE_ID PK
        VARCHAR2 GAME_TYPE
        NUMBER SCORE
        DATE SCORE_DATE "DEFAULT SYSDATE"
        NUMBER MEMBER_ID FK "기록한 회원"
    }
```
- 모든 관계는 **비식별 관계**이며, 각 테이블은 시퀀스 번호를 PK로 가집니다.
- `BOARD_LIKE`는 `(BOARD_ID, MEMBER_ID)`로 한 회원이 한 글에 한 번만 좋아요할 수 있습니다.
- 게임 기록은 플레이할 때마다 쌓고, 랭킹에서는 `ROW_NUMBER()`로 회원별 최고 기록만 고릅니다.

<br>

## 🏗 프로젝트 구조
![프로젝트 구조](docs/프로젝트_구조_마인드맵.png)

```
src/main/java/com/example/semiproject
 ├ controller   요청 받기, 권한 확인, 화면 또는 JSON 반환
 ├ service      비즈니스 로직 (GameService: 게임 정보·점수 검증, HotBoardService: 화제의 글)
 ├ mapper       MyBatis 인터페이스
 └ dto          데이터 운반 객체
src/main/resources
 ├ mappers      SQL (XML)
 ├ templates    Thymeleaf 화면 (main, member, board, game, mypage, fragments)
 └ static       css, js (like.js, comment.js, game-common.js, 게임 4종)
```

<br>

## 🔗 URL · API
<details>
<summary>화면 URL</summary>

| 메서드 | URL | 설명 | 권한 |
|---|---|---|---|
| GET | `/main` | 메인 | 누구나 |
| GET · POST | `/member/join` | 회원가입 | 누구나 |
| GET · POST | `/member/login` | 로그인 | 누구나 |
| GET | `/member/logout` | 로그아웃 | 누구나 |
| GET | `/board/list?keyword=&page=` | 게시글 목록 | 누구나 |
| GET | `/board/detail/{id}` | 게시글 상세 | 누구나 |
| GET · POST | `/board/write` | 글 작성 | 로그인 |
| GET · POST | `/board/update/{id}` | 글 수정 | 작성자 |
| POST | `/board/delete/{id}` | 글 삭제 | 작성자 |
| GET | `/game` | 게임 목록 | 누구나 |
| GET | `/game/{type}` | 게임 화면 | 누구나 |
| GET | `/game/rank?type=&page=` | 랭킹 | 누구나 |
| GET | `/mypage?page=` | 마이페이지 | 로그인 |
</details>

<details>
<summary>AJAX API (JSON)</summary>

| 메서드 | URL | 설명 | 권한 |
|---|---|---|---|
| POST | `/board/like/{id}` | 좋아요 / 취소 | 로그인 |
| POST | `/comment/insert` | 댓글 작성 | 로그인 |
| POST | `/comment/delete/{id}` | 댓글 삭제 | 댓글 작성자 |
| POST | `/game/score` | 게임 기록 저장 | 로그인 |

응답 형식: `{ "success": true, ... }` / `{ "success": false, "message": "..." }`
</details>

<br>

## 🔥 트러블 슈팅
| 문제 | 해결 |
|---|---|
| **화제의 글**: `@Scheduled`로 10분마다 조회수를 찍어 비교했더니 최대 10분 늦게 반영되고, 방문자가 없어도 DB 전체를 읽음 | 글을 볼 때마다 **조회 시각을 메모리(`ConcurrentHashMap`)에 기록**하는 이벤트 방식으로 변경 → 실시간, DB 부담 없음 |
| **JS 수정 미반영**: 고친 JS가 브라우저에 적용되지 않음 | 브라우저 캐시 때문. `th:src="@{/js/runner.js(v=5)}"`처럼 버전을 붙여 해결 |
| **충돌 뚫림**: 점프 러너가 빨라지면 장애물을 통과할 수 있음 | 한 프레임을 최대 20px 이동 단위로 나눠 계산 (서브스텝) |
| **난이도**: 최고 속도에서 장애물 간격이 너무 넓음 | 물리 시뮬레이션으로 최소 간격을 구해 공식 재설계, 자동 플레이 테스트로 검증 |
| **ERD**: FK가 중복으로 넘어옴 | 식별 관계 → 비식별 관계로 변경 |

자세한 내용은 [노션 트러블 슈팅](노션_공개_링크)에 정리했습니다.

<br>

## ▶ 실행 방법
1. Oracle에 테이블 5개와 시퀀스 5개(`SEQ_MEMBER`, `SEQ_BOARD`, `SEQ_COMMENT`, `SEQ_LIKE`, `SEQ_SCORE`)를 만듭니다.
2. `src/main/resources/application.properties`에 DB 접속 정보를 입력합니다.
3. 실행 후 http://localhost:8100 에 접속합니다.
