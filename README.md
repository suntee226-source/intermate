# InterMate Backend

> **AI 기술면접 연습 서비스 InterMate의 백엔드 API 서버**
> 검수된 면접 질문을 DB에서 출제하고, 사용자의 답변을 AI가 채점 기준에 따라 판정하며, 점수는 서버가 계산합니다.

- 서비스: https://intermate.site
- API: https://api.intermate.site
- 프론트엔드: Vite + React (별도 저장소, Vercel 배포)

---

## 목차

1. [서비스 소개](#서비스-소개)
2. [주요 기능](#주요-기능)
3. [기술 스택](#기술-스택)
4. [시스템 아키텍처](#시스템-아키텍처)
5. [AI 채점 구조](#ai-채점-구조)
6. [시작하기 (로컬 실행)](#시작하기-로컬-실행)
7. [환경 변수](#환경-변수)
8. [테스트](#테스트)
9. [프로젝트 구조](#프로젝트-구조)
10. [API 개요](#api-개요)
11. [DB 스키마와 마이그레이션](#db-스키마와-마이그레이션)
12. [배포와 CI/CD](#배포와-cicd)
13. [브랜치 전략](#브랜치-전략)
14. [관련 문서](#관련-문서)

---

## 서비스 소개

InterMate는 IT 직무·난이도에 맞는 면접 질문을 DB에서 조회해 출제하고, 사용자의 답변(음성·텍스트)에 AI가 피드백·점수·개선 방향을 제공하는 면접 연습 서비스입니다.

| 원칙 | 내용 |
|---|---|
| 검수된 질문 출제 | AI가 질문을 그때그때 만들지 않고, 미리 검수한 질문을 DB에서 골라 출제합니다. 품질과 난이도가 흔들리지 않습니다. |
| 정해진 채점 근거 | 질문마다 핵심 포인트와 흔한 오개념을 채점 기준으로 등록합니다. AI는 기준 충족 여부만 판정하고, 점수는 서버가 가중치로 계산합니다. 같은 답변이면 같은 점수가 나옵니다. |
| 약점 재연습 | 답변에서 빠진 핵심 포인트는 꼬리 질문으로 한 번 더 묻고, 완료한 면접은 같은 질문으로 재면접해 이전 기록과 비교할 수 있습니다. |

**주 타겟**: IT 개발 직군 기술면접을 준비하는 취준생, 개발자를 희망하는 비전공자

---

## 주요 기능

핵심 흐름: **DB 질문 출제 → 답변 제출 → AI 판정 및 서버 점수 계산 → 결과 조회 → 동일 질문 재면접**

- **회원 인증**: 이메일 인증(6자리 코드) 자체 로그인, 비밀번호 재설정, 카카오·네이버·구글 소셜 로그인(OAuth2)
- **면접 설정**: IT 직무 대분류 6개 / 소분류 30개, 난이도(초급·중급·고급), 질문 수 1~10개(기본 5개)
- **면접 진행**: 질문별 제한시간, 음성(STT) 또는 텍스트 답변(최대 5,000자), 비동기 채점, 메인 질문당 꼬리 질문 최대 1개
- **AI 컨설팅**: 답변별 잘한 점·보완할 점, 면접 총점(0~100). 피드백과 총점은 면접 **완료 후**에만 노출
- **면접 기록 관리**: 완료 기록·피드백·모범 답변 조회, 동일 질문 재면접, 같은 분야 두 기록의 질문 단위 비교
- **마이페이지 통계**: 완료 횟수·평균·최고점, 분야별 강점/약점, 취약 질문 목록
- **게시판**: 소통·정보·건의 3유형, 게시글/댓글 CRUD (조회는 비회원 가능)
- **질문 건의 / 관리자**: 회원이 질문을 건의하면 관리자가 유사 질문을 확인하고 채점 기준을 붙여 승인하거나 사유와 함께 반려

### 사용자 유형

| 액터 | 권한 |
|---|---|
| 비회원 | 회원가입, 로그인, 비밀번호 재설정, 게시글·댓글 조회 |
| 회원 (`USER`) | 비회원 기능 + 면접, 기록·통계, 질문 건의, 게시글·댓글 작성 |
| 관리자 (`ADMIN`) | 회원 기능 + 회원 조회, 질문 건의 심사, 유사 질문 검색 |

### 면접 분야

| 대분류 | 소분류 |
|---|---|
| 프론트엔드 | JavaScript, TypeScript, React, Node.js, HTML/CSS, 브라우저 |
| 백엔드 | Java, Spring Boot, REST API, JPA, SQL, 기타 서버 프레임워크 |
| 데이터 및 AI | Python, SQL, 통계, 머신러닝, 데이터 처리 |
| 정보보안 | 네트워크, 암호화, 인증·인가, 웹 보안 |
| 클라우드·DevOps | 리눅스, 도커, CI/CD, AWS, 쿠버네티스 |
| 앱 개발 | 안드로이드, 코틀린, 스위프트, 앱 생명주기 |

---

## 기술 스택

| 구분 | 기술 |
|---|---|
| 언어 / 프레임워크 | Java 21, Spring Boot 4.2 |
| 웹 / 보안 | Spring Web MVC, Spring Security, OAuth2 Client, Bean Validation |
| 데이터 | Spring Data JPA, MySQL 8.4, Flyway (운영 마이그레이션) |
| AI | Spring AI 2.1 (OpenAI), 채점 모델 `gpt-5.4-mini`, strict JSON 스키마 구조화 출력 |
| 인증 | JWT (jjwt 0.12), Refresh Token HttpOnly 쿠키, OAuth2 (Google·Kakao·Naver) |
| 메일 | Spring Mail (Gmail SMTP), 로컬은 Mailpit |
| 문서 / 모니터링 | springdoc-openapi (Swagger UI, 로컬 전용), Spring Actuator |
| 테스트 | JUnit, Testcontainers (MySQL), 채점 평가 태스크 (`gradingEval`) |
| 인프라 | AWS EC2 (서울), Amazon ECR, Docker Compose, Nginx, Let's Encrypt (Certbot) |
| CI/CD | GitHub Actions (OIDC로 AWS 인증, 액세스 키 미저장) |

---

## 시스템 아키텍처

```
[사용자 브라우저]
   ├─ https://intermate.site ─────────────► Vercel (Vite + React)
   └─ https://api.intermate.site (443) ──► EC2 ─┬─ Nginx (HTTPS 종료, 리버스 프록시)
                                                ├─ Spring Boot :8080 ──► OpenAI / Gmail SMTP / OAuth
                                                └─ MySQL :3306 (Docker Volume)

[개발자] push ─► GitHub ─► GitHub Actions (테스트 → 이미지 빌드) ─► Amazon ECR ─► EC2 에서 pull + compose up
```

- 외부에 열리는 포트는 Nginx의 80/443뿐이며, 앱(8080)·관리(8081)·DB(3306)는 컨테이너 네트워크 안에서만 사용합니다.
- 프론트와 API가 같은 사이트(`intermate.site`) 아래에 있어 Refresh Token 쿠키가 서드파티 쿠키 차단에 걸리지 않습니다.

---

## AI 채점 구조

벡터 RAG 없이, 출제된 `question_id`로 검수된 채점 기준을 조회해 프롬프트에 넣는 방식입니다. 질문이 DB에 정해져 있어 근거가 ID 하나로 결정되므로 임베딩·벡터 DB가 필요 없습니다.

### 판정과 점수 계산

- **핵심 포인트(KP)**: 질문마다 3~6개, 가중치 합은 항상 100. 모델은 포인트마다 답변에서 근거를 인용한 뒤 `FULL / PARTIAL / NONE` 중 하나로 판정합니다.
- **오개념(MC)**: 답변이 같은 주장을 할 때만 탐지로 표시하고, 탐지된 오개념마다 정해진 점수를 감점합니다.
- 모델에는 가중치와 감점 값을 넘기지 않으며, 애매하면 낮은 쪽으로 판정하도록 지시합니다.

```
답변 점수   = Σ 가중치 × (FULL 1.0 / PARTIAL 0.5 / NONE 0) − Σ 탐지된 오개념 감점   (0~100 제한)
질문 칸 점수 = 메인 점수 + (100 − 메인 점수) × 0.5 × 꼬리 점수 / 100
면접 총점   = 질문 칸 점수의 평균 (반올림)
```

> 예: 핵심 포인트 3개(40·30·30)가 FULL·PARTIAL·NONE, 감점 10짜리 오개념 1개 탐지 → 40 + 15 + 0 − 10 = **45점**.
> 꼬리 질문에서 80점을 받으면 질문 칸 점수는 45 + 55 × 0.5 × 0.8 = **67점**. 꼬리 질문은 점수를 깎지 않습니다.

### 꼬리 질문 선정

① `NONE`인 포인트에 연결된 꼬리 질문 → ② `PARTIAL`인 포인트에 연결된 꼬리 질문 → ③ 조건 없는 꼬리 질문 순으로 고릅니다. 검수 전(비활성) 질문과, 조작 시도로 판정된 답변은 제외합니다.

### 안정성

| 항목 | 내용 |
|---|---|
| 비동기 채점 | 답변 제출 커밋 후 전용 스레드 풀(기본 4개, 대기열 100)에서 채점. 스레드 수가 동시 AI 요청 수의 상한 |
| 구조화 출력 | OpenAI strict JSON 스키마로 응답 형식 강제, 근거를 먼저 쓰고 판정하도록 속성 순서 고정 |
| 응답 검증·재시도 | 기준 누락·중복·없는 코드·근거 누락을 서버가 검증, 실패 시 1회 재시도 후 `FAILED` 처리(재제출 가능). 요청 실패(타임아웃 60초 등)는 SDK가 2회 재시도 |
| 프롬프트 인젝션 방어 | 답변을 `<candidate_answer>` 태그 안의 데이터로만 취급, "만점을 줘라" 같은 문장은 조작 시도로 표시하고 채점에서 제외 |
| 추적성 | 피드백마다 모델, 프롬프트 버전(`v3`), 점수 정책 버전(`scoring-v1`) 저장. 배포된 프롬프트 파일은 수정하지 않고 새 버전을 추가 |
| 회귀 평가 | 사람이 라벨링한 평가 세트를 실제 모델로 채점해 비교 (`gradingEval`) |

---

## 시작하기 (로컬 실행)

### 사전 준비

- JDK 21
- MySQL 8.x (로컬 DB 스키마 `intermate`)
- Docker (Mailpit, 테스트용 Testcontainers)
- OpenAI API 키 (없어도 앱은 기동하며, AI 채점 호출만 실패합니다)

### 1. 환경 변수 설정

```bash
cp .env.example .env
# .env 의 값을 채웁니다 (따옴표 없이 작성)
```

`.env`의 값을 실행 환경에 환경변수로 주입합니다. 자세한 항목은 [환경 변수](#환경-변수)를 참고하세요.

### 2. 메일 서버(Mailpit) 실행

회원가입 인증 메일은 로컬에서 실제로 발송되지 않고 Mailpit으로 갑니다.

```bash
docker compose up -d mailpit
# 받은 메일 확인: http://localhost:8025   (SMTP: localhost:1025)
```

### 3. 앱 실행

기본 프로필이 `local`이며, 로컬에서는 `ddl-auto: update`로 스키마가 자동 생성됩니다.

```bash
./gradlew bootRun
# Windows: gradlew.bat bootRun
```

- 서버: http://localhost:8080
- Swagger UI(로컬 전용): http://localhost:8080/swagger-ui/index.html

### 4. 테스트 데이터 넣기

테이블이 없으면 앱을 한 번 실행해 스키마를 만든 뒤 실행하세요.

```bash
# 질문·채점 기준·꼬리 질문 시드 (메인 질문 50개, 꼬리 질문 29개). 여러 번 실행해도 중복되지 않습니다
mysql -u root -p intermate < scripts/local/interview-seed.sql

# 로컬 관리자 계정 (운영 DB에는 실행 금지)
mysql -u root -p intermate < scripts/local/admin-seed.sql
```

> 시드 질문은 분야·난이도별로 수가 적어서 하위 카테고리를 고르면 질문 수가 부족할 수 있습니다. 이때 `409 NOT_ENOUGH_QUESTIONS`가 반환되니 질문 수를 줄이세요.
> 자세한 내용은 [`scripts/local/README.md`](scripts/local/README.md)를 참고하세요.

---

## 환경 변수

| 변수 | 필수 | 설명 |
|---|---|---|
| `DB_URL` | ✅ | 로컬 DB JDBC URL |
| `DB_USERNAME` | | DB 사용자 (기본 `root`) |
| `DB_PASSWORD` | ✅ | DB 비밀번호 |
| `OPENAI_API_KEY` | AI 채점 시 | OpenAI API 키 |
| `OPENAI_CHAT_MODEL` | | 채점 모델 (기본 `gpt-5.4-mini`) |
| `OPENAI_REASONING_EFFORT` | | 추론 강도 (기본 `medium`). `reasoning_effort`를 지원하지 않는 모델을 쓰면 빈 값으로 둘 것 |
| `JWT_SECRET` | ✅ | JWT 서명 키 |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | ✅ | 인증 메일 발송 계정 (Gmail은 2단계 인증 후 발급한 앱 비밀번호) |
| `GOOGLE_*` / `KAKAO_*` / `NAVER_*` | | 소셜 로그인 `CLIENT_ID`·`CLIENT_SECRET`. 비워 두면 해당 소셜 로그인만 동작하지 않음 |
| `FRONTEND_URL` | 운영 | 소셜 로그인 후 리다이렉트할 프론트 주소 (`prod` 프로필 전용) |

> ⚠️ 비밀값은 저장소에 올리지 않습니다. `.env`는 `.gitignore`에 포함되어 있습니다.

---

## 테스트

```bash
./gradlew test
```

- Testcontainers로 MySQL 컨테이너를 띄우므로 **Docker가 실행 중**이어야 합니다.
- `FlywaySchemaValidationTest`는 빈 MySQL → Flyway → Hibernate validate 순서를 재현해 마이그레이션 누락을 CI에서 잡아냅니다.
- 실제 OpenAI API를 호출하는 채점 평가는 일반 테스트에서 제외되며, 아래 태스크로만 실행합니다 (API 비용 발생).

```bash
./gradlew gradingEval -Peval.repeats=3 -Peval.filter=Q04
# 리포트: build/reports/grading-eval
```

현재 설정(`gpt-5.4-mini`, 추론 강도 medium, 39건 × 2회) 기준 판정 정확 일치율 95.1%, 점수 오차 1.26점, 평균 응답 5.1초(p95 8.7초)입니다.

---

## 프로젝트 구조

```
.
├── src/main/java/com/example/interview_backend
│   ├── config/                 # 공통 설정
│   ├── security/               # JWT·Spring Security 설정
│   ├── common/                 # ai, util, error, entity 등 공통 모듈
│   └── domain/
│       ├── auth/               # 이메일 인증, 로그인, 토큰, 만료 데이터 정리
│       ├── member/             # 회원
│       ├── category/           # 면접 분야 트리
│       ├── question/           # 질문·채점 기준
│       ├── interview/          # 면접 세션·답변
│       ├── grading/            # AI 채점, 점수 계산, 꼬리 질문 선정
│       ├── mypage/             # 요약·통계·기록 비교
│       ├── board/              # 게시판·댓글
│       ├── questionsubmission/ # 질문 건의
│       └── admin/              # 회원·질문 건의 관리
├── src/main/resources
│   ├── application*.yaml       # 공통 / local / prod 설정
│   ├── db/migration/           # Flyway 마이그레이션 (V1~V5)
│   ├── prompts/grading/        # 채점 프롬프트 (버전별 파일)
│   └── mail/                   # 메일 템플릿
├── src/test                    # 단위·통합·채점 평가 테스트
├── scripts/                    # 로컬 시드(local), 초기 질문 시드(seed)
├── deploy/                     # 운영 compose, nginx, EC2 설정 스크립트
├── docs/deployment/            # 배포 가이드, AWS 정책 JSON
├── .github/workflows/          # CI/CD
├── Dockerfile
└── docker-compose.yml          # 로컬 보조 서비스 (Mailpit)
```

각 도메인은 `controller` / `service` / `repository` / `entity` / `dto` 계층으로 나뉩니다.

---

## API 개요

모든 API는 `https://api.intermate.site` 아래에 있습니다. 접근 구분은 **공개** / **회원**(Access Token) / **관리자**(`ADMIN`)입니다.

| 영역 | 주요 경로 | 접근 |
|---|---|---|
| 인증 | `/api/auth/**` (이메일 인증, 회원가입, 로그인, 토큰 재발급, 로그아웃, 비밀번호 재설정) | 공개 |
| 소셜 로그인 | `/oauth2/authorization/{provider}` | 공개 |
| 회원 | `/api/members/me` | 회원 |
| 분야 | `/api/categories` | 회원 |
| 면접 | `/api/interview-sessions` (시작, 조회, 재면접 `/retry`, 완료 `/completion`, 중단 `/abandonment`) | 회원 |
| 답변 | `/api/answers/{id}/submission`, `/api/answers/{id}` (채점 상태) | 회원 |
| 마이페이지 | `/api/me/summary`, `/stats/categories`, `/weak-questions`, `/interviews`, `/interviews/compare` | 회원 |
| 게시판 | `/api/boards`, `/api/boards/{boardId}/comments`, `/api/comments/{id}` | 조회 공개 / 작성·수정·삭제 회원 |
| 질문 건의 | `/api/question-submissions` | 회원 |
| 관리자 | `/api/admin/members`, `/api/admin/question-submissions`, `/api/admin/questions/similar-search` | 관리자 |

- 오류 응답은 공통 형식(오류 코드 + 메시지)입니다.
- 다른 회원의 면접·답변은 존재 여부를 드러내지 않도록 `404`로 응답합니다.
- 전체 명세는 로컬 Swagger UI에서 확인하세요. 운영에서는 Swagger UI와 API 문서가 비활성화되어 있습니다.

### 상태 정의

| 대상 | 상태 |
|---|---|
| 면접 세션 | `IN_PROGRESS` → `GRADING` → `COMPLETED` / `ABANDONED` |
| 답변 | `PENDING` → `GRADING` → `COMPLETED` / `FAILED` (실패 시 재제출) |
| 질문 건의 | `PENDING` / `APPROVED` / `REJECTED` / `CANCELED` |
| 회원 | `ACTIVE` / `SUSPENDED` / `WITHDRAWN` |

### 주요 정책

- 회원당 진행 중인 면접은 1개만 가능합니다 (중복 시작은 `409`).
- 이메일 인증 코드는 유효 5분, 재발송 간격 60초, 5회 초과 입력 시 무효입니다.
- Access Token 30분, Refresh Token 14일(HttpOnly 쿠키, 서버에는 해시만 저장)입니다.
- 15분 내 로그인 실패가 계정+IP 5회 / 계정 20회 / IP 30회에 도달하면 15분간 차단합니다.
- 비밀번호는 BCrypt, 이메일 인증 코드와 Refresh Token은 해시로만 저장합니다.

---

## DB 스키마와 마이그레이션

현재 13개 테이블: `members`, `login_sessions`, `refresh_tokens`, `email_verifications`, `categories`, `questions`, `question_criteria`, `interview_sessions`, `interview_answers`, `ai_feedbacks`, `board_posts`, `board_comments`, `question_submissions`

- 필수 CRUD는 `interview_sessions → interview_answers → ai_feedbacks`에서 일어납니다.
- **운영 DB는 Flyway로만 스키마를 변경**하고 Hibernate는 `validate`만 수행합니다.
- 이미 적용된 마이그레이션 파일은 수정하지 않고 새 버전을 추가합니다. CI에서 마이그레이션 누락을 검사합니다.
- 로컬(`local` 프로필)은 `ddl-auto: update`를 사용합니다.
- 질문 출제 후보 조회에는 복합 커버링 인덱스(`idx_questions_candidate`)를 사용합니다.

---

## 배포와 CI/CD

| 이벤트 | 동작 |
|---|---|
| PR (`develop`, `main`) / 수동 실행 | 테스트 |
| `main` 푸시 | 테스트 → Docker 이미지 빌드 → Amazon ECR 푸시 → EC2 배포(pull + compose up) → 스모크 테스트 |

- 운영 구성은 `deploy/docker-compose.prod.yml` (nginx · app · mysql · certbot)입니다.
- EC2 최초 설정은 `deploy/scripts/setup-ec2.sh`, 인증서 발급은 `deploy/scripts/init-letsencrypt.sh`를 사용합니다.
- 운영 프로필(`prod`)은 Flyway 사용, `ddl-auto: validate`, CORS 허용 출처를 운영 도메인으로 제한, Swagger 비활성화를 적용합니다.
- 스모크 테스트에서 운영 Swagger가 `404`인지도 확인합니다.
- 단계별 절차는 [`docs/deployment/README.md`](docs/deployment/README.md)를 참고하세요.

### 보안·운영 요약

- 무상태(JWT) 구조이며 `/api/admin/**`는 `ADMIN`만 접근합니다.
- 운영 Refresh Token 쿠키는 `HttpOnly`, `Secure`, `SameSite=None`입니다.
- 면접 시작·완료·채점 저장·건의 심사는 행 잠금으로 중복 처리를 방지합니다.
- AI 장애 시 타임아웃 60초, 채점 실패 답변은 `FAILED`로 표시해 재제출을 허용하고, 채점 대기열이 가득 차면 즉시 실패 처리합니다.
- 만료·폐기된 로그인 세션, Refresh Token, 이메일 인증 기록은 7일 보관 후 매일 04:00에 삭제합니다.

---

## 브랜치 전략

```
feature/* ──PR──► develop ──PR──► main (머지 시 운영 배포)
```

PR 템플릿과 이슈 템플릿은 `.github/` 아래에 있습니다.

---

## 관련 문서

- [로컬 개발 환경 가이드](scripts/local/README.md)
- [배포 가이드](docs/deployment/README.md)
- 서비스 기획서: `InterMate_기획서.pdf`
