# 로컬 개발 환경

로컬에서 테스트 데이터를 넣고 앱을 실행하는 방법입니다. 면접 흐름은 프론트엔드에서 확인합니다.

## 1. 테스트 질문 넣기

```powershell
mysqlsh --sql -u root -p --database intermate -f scripts/local/interview-seed.sql
```

`mysql` 클라이언트가 있으면 `mysql -u root -p intermate < scripts/local/interview-seed.sql` 도 됩니다.

| 상위 카테고리 | 하위 카테고리 |
|---|---|
| 프론트엔드 | JavaScript, TypeScript, React, Node.js, HTML/CSS, 브라우저 |
| 백엔드 | Java, Spring Boot, REST API, JPA, SQL, 기타 서버 프레임워크 |
| 데이터 및 AI | Python, SQL, 통계, 머신러닝, 데이터 처리 |
| 정보보안 | 네트워크, 암호화, 인증·인가, 웹 보안 |
| 클라우드·DevOps | 리눅스, 도커, CI/CD, AWS, 쿠버네티스 |
| 앱 개발 | 안드로이드, 코틀린, 스위프트, 앱 생명주기 |

- 메인 질문 50개(채점 기준 포함)와 꼬리 질문 29개가 들어갑니다. 꼬리 질문은 대부분 BEGINNER 질문에 있고, 메인 답변에서 특정 핵심 포인트를 빠뜨렸을 때(NONE 우선, PARTIAL 차선) 출제됩니다.
- 여러 번 실행해도 중복으로 들어가지 않습니다. 테이블이 없으면 앱을 한 번 실행해 `ddl-auto: update`로 만든 뒤 실행하세요.
- 상위 카테고리·난이도별 메인 질문 수

| | BEGINNER | INTERMEDIATE | ADVANCED |
|---|---|---|---|
| 프론트엔드 | 5 | 3 | 1 |
| 백엔드 | 6 | 4 | 1 |
| 데이터 및 AI | 4 | 3 | 1 |
| 정보보안 | 5 | 2 | 1 |
| 클라우드·DevOps | 4 | 3 | 1 |
| 앱 개발 | 4 | 2 | 0 |

  하위 카테고리를 고르면 질문이 1~2개뿐이라 질문 수를 줄여야 합니다. 부족하면 409(`NOT_ENOUGH_QUESTIONS`)가 납니다.

## 관리자 계정 넣기 (#79)

관리자 페이지(프론트 `/admin`)를 확인할 때 쓰는 로컬 전용 계정입니다. 이메일과 비밀번호는 스크립트 맨 위 주석에 있습니다.

```powershell
mysqlsh --sql -u root -p --database intermate -f scripts/local/admin-seed.sql
```

- 여러 번 실행해도 되고, 이미 있으면 역할만 `ADMIN`으로 되돌립니다.
- **운영 DB에는 실행하지 않습니다.** 운영에서는 관리자로 쓸 계정으로 정상 가입한 뒤 스크립트 주석의 `UPDATE` 문으로 역할만 바꿉니다.

## 2. 앱 실행

`.env`의 값(특히 `OPENAI_API_KEY`)을 환경변수로 넣고 `SPRING_PROFILES_ACTIVE=local`로 실행합니다.
회원가입 인증 메일은 Mailpit으로 갑니다: `docker compose up -d mailpit` → http://localhost:8025

## 구성

| 파일 | 역할 |
|---|---|
| `scripts/local/interview-seed.sql` | 테스트 카테고리·질문·채점 기준·꼬리 질문 |
| `scripts/local/admin-seed.sql` | 로컬 관리자 계정 |
