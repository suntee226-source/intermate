# InterMate 배포 가이드

시스템 아키텍처 그림 그대로 배포하는 절차입니다. 위에서부터 순서대로 진행하세요.

```
[사용자 브라우저]
   ├─ https://intermate.site ─────────────► Vercel (Vite + React, 정적·CDN)
   └─ https://api.intermate.site (443) ──► EC2 ─┬─ Nginx (HTTPS 종료, 리버스 프록시)
                                                ├─ Spring Boot :8080 ──► OpenAI / Gmail SMTP / OAuth
                                                └─ MySQL :3306 (Docker Volume)
[개발자] push ─► GitHub ─► GitHub Actions (Test → Build) ─► Amazon ECR ─► SSH → EC2 에서 pull + compose up
                    └─► Vercel 자동 배포 (프론트)
```

## 0. 도메인 설계

| 주소 | 가리키는 곳 | 용도 |
|---|---|---|
| `intermate.site` | Vercel | 프론트 (대표 주소) |
| `www.intermate.site` | Vercel | `intermate.site` 로 리다이렉트 |
| `api.intermate.site` | EC2 탄력적 IP | 백엔드 API (Nginx) |

프론트와 API가 **같은 사이트(intermate.site)** 아래에 있어서 Refresh Token 쿠키(HttpOnly, `SameSite=None; Secure`)가
브라우저의 서드파티 쿠키 차단에 걸리지 않습니다. Vercel 기본 주소(`*.vercel.app`)로 접속하면 이 이점이 사라지므로
운영에서는 반드시 `intermate.site` 로 접속합니다.

## 이 저장소에 추가된 파일

| 파일 | 역할 |
|---|---|
| `Dockerfile` | 2단계 빌드(JDK로 bootJar → JRE 실행 이미지), non-root 실행, 헬스체크용 curl |
| `.dockerignore` | `.env`·빌드 산출물이 이미지에 들어가지 않게 |
| `deploy/docker-compose.prod.yml` | EC2 운영 구성: nginx · app · mysql · certbot |
| `deploy/nginx/conf.d/api.conf` | HTTPS, HTTP→HTTPS 리다이렉트, `X-Forwarded-*` 전달, 타임아웃 180초 |
| `deploy/.env.example` | 서버 `.env` 템플릿 |
| `deploy/scripts/setup-ec2.sh` | EC2 최초 설정 (Docker, AWS CLI, 스왑 2GB, 시간대) |
| `deploy/scripts/init-letsencrypt.sh` | Let's Encrypt 인증서 최초 발급 |
| `.github/workflows/ci-cd.yml` | PR(main·develop)·수동 실행: 테스트 / main 푸시: 테스트 → ECR 푸시 → SSH 로 EC2 배포 → 스모크 테스트 |
| `docs/deployment/aws/*.json` | IAM 신뢰 정책 · ECR 푸시 권한 · ECR 수명 주기 정책 |
| `src/main/resources/application-prod.yaml` | Flyway 사용 + `ddl-auto: validate`, `forward-headers-strategy`, CORS 필수화, SQL 로그 끔 |
| `src/main/resources/db/migration/V1__init.sql` | 운영 DB 초기 스키마 (Flyway) |
| `FlywaySchemaValidationTest` | 빈 MySQL → Flyway → Hibernate validate 를 CI 에서 재현해 마이그레이션 누락을 잡음 |
| 프론트 `vercel.json` | SPA 새로고침 404 방지 rewrite |
| 프론트 `.github/workflows/ci-cd.yml` | PR: 빌드 확인 / main 푸시: Vercel CLI 로 운영 배포 (6단계) |

---

## 1. 준비물 체크리스트

- [ ] AWS 계정 (루트 계정 MFA 설정, 작업용 IAM 사용자 권장)
- [ ] 가비아 도메인 `intermate.site` (구매 완료)
- [ ] GitHub 조직 `ai-dev-interview-coach` 의 backend / frontend 저장소 관리자 권한
- [ ] Vercel 계정 (GitHub 로 로그인)
- [ ] 운영용 비밀값: OpenAI API 키, Gmail 앱 비밀번호, Google·Kakao·Naver OAuth 키
- [ ] 로컬 PC에 SSH 클라이언트 (Windows 10 이상 기본 내장)

---

## 2. AWS 설정 (리전: 서울 `ap-northeast-2`)

콘솔 오른쪽 위 리전이 **아시아 태평양(서울)** 인지 먼저 확인합니다.

### 2-1. 예산 알림 (권장, 3분)

Billing → Budgets → 예산 생성 → 월 $20 등으로 만들고 80% 도달 시 메일 알림. 실수로 큰 인스턴스를 켜 두는 사고를 막습니다.

### 2-2. ECR 리포지토리 만들기

1. ECR → Private registry → **리포지토리 생성**
2. 이름: `intermate-backend`
3. 태그 변경 가능성(Tag immutability): **Mutable** (`latest` 태그를 덮어쓰므로)
4. 생성 후 리포지토리 → **수명 주기 정책** → JSON 편집에 [`aws/ecr-lifecycle-policy.json`](aws/ecr-lifecycle-policy.json) 붙여넣기 (최근 10개만 보관)
5. 리포지토리 URI 앞부분을 메모: `<ACCOUNT_ID>.dkr.ecr.ap-northeast-2.amazonaws.com` → 서버 `.env` 의 `ECR_REGISTRY`

### 2-3. GitHub Actions 가 ECR 에 푸시할 IAM 역할 (OIDC, 액세스 키 없음)

1. IAM → **자격 증명 공급자** → 공급자 추가
   - 유형: OpenID Connect
   - 공급자 URL: `https://token.actions.githubusercontent.com`
   - 대상(Audience): `sts.amazonaws.com`
2. IAM → 정책 → 정책 생성 → JSON 에 [`aws/ecr-push-policy.json`](aws/ecr-push-policy.json) 붙여넣기 (`<ACCOUNT_ID>` 를 본인 12자리 계정 ID로 교체) → 이름 `IntermateEcrPush`
3. IAM → 역할 → 역할 생성 → **사용자 지정 신뢰 정책** → [`aws/github-oidc-trust-policy.json`](aws/github-oidc-trust-policy.json) 붙여넣기 (`<ACCOUNT_ID>` 교체)
   - `sub` 조건 때문에 **backend 저장소의 main 브랜치** 워크플로만 이 역할을 쓸 수 있습니다
   - 이 저장소는 GitHub OIDC 의 **불변 식별자(immutable subject)** 를 써서 `sub` 에 조직·저장소 ID 가 붙습니다.
     `repo:ai-dev-interview-coach/backend:...` 처럼 이름만 쓰면 `Not authorized to perform sts:AssumeRoleWithWebIdentity` 로 거부됩니다.
     실제 접두사는 아래 명령의 `sub_claim_prefix` 로 확인합니다 (저장소를 옮기거나 새로 만들면 ID 가 바뀜)

     ```powershell
     gh api repos/ai-dev-interview-coach/backend/actions/oidc/customization/sub
     ```

     결과 예: `repo:ai-dev-interview-coach@361162942/backend@1472476129` → 신뢰 정책의 `sub` 는 이 값 뒤에 `:ref:refs/heads/main`
4. 권한 정책으로 `IntermateEcrPush` 연결 → 역할 이름 `GitHubActionsIntermateDeploy`
5. 생성된 역할의 **ARN** 을 메모 → GitHub Secret `AWS_ROLE_ARN`

### 2-4. EC2 가 ECR 에서 이미지를 받을 IAM 역할

1. IAM → 역할 → 역할 생성 → 신뢰할 수 있는 엔터티: **AWS 서비스 / EC2**
2. 권한: `AmazonEC2ContainerRegistryReadOnly`
3. 역할 이름: `IntermateEc2Role`

서버에 AWS 액세스 키를 저장하지 않아도 `aws ecr get-login-password` 가 이 역할로 동작합니다.

### 2-5. 보안 그룹

EC2 → 보안 그룹 → 생성 `intermate-sg`

| 유형 | 포트 | 소스 | 이유 |
|---|---|---|---|
| SSH | 22 | `0.0.0.0/0` | GitHub Actions 러너 IP가 매번 바뀜. **키 인증만 허용** (Ubuntu AMI 기본값) |
| HTTP | 80 | `0.0.0.0/0`, `::/0` | 인증서 발급·갱신, HTTPS 리다이렉트 |
| HTTPS | 443 | `0.0.0.0/0`, `::/0` | API |

8080, 8081, 3306 은 **절대 열지 않습니다.** (8081 actuator 는 인증 없이 열려 있음)

> SSH 를 전 세계에 여는 게 부담되면 나중에 AWS SSM Run Command 방식으로 바꿀 수 있습니다. 처음에는 키 인증 + 22 포트로 충분합니다.

### 2-6. EC2 인스턴스 생성

EC2 → 인스턴스 시작

| 항목 | 값 |
|---|---|
| 이름 | `intermate-prod` |
| AMI | **Ubuntu Server 24.04 LTS** (64비트 x86) |
| 인스턴스 유형 | **t3.small** (2 vCPU / 2GB) 권장. Spring + MySQL + Nginx 를 한 대에 올리므로 t3.micro(1GB)는 스왑을 써도 빠듯합니다 |
| 키 페어 | 새로 생성 `intermate-key` (ED25519, .pem) → 안전한 곳에 보관 |
| 네트워크 | 기본 VPC, 퍼블릭 IP 자동 할당 활성화, 보안 그룹 `intermate-sg` |
| 스토리지 | **gp3 30GB** (Docker 이미지·MySQL·로그). ⚠️ 기본값 8GB 를 그대로 두면 스왑 2GB 와 이미지(MySQL 만 약 800MB)로 첫 배포 때 `no space left on device` 가 납니다 |
| 고급 세부 정보 → IAM 인스턴스 프로파일 | `IntermateEc2Role` |

> t4g(Graviton, ARM)를 고르면 `ci-cd.yml` 의 이미지 빌드를 buildx 로 `linux/arm64` 빌드하도록 바꿔야 합니다.

### 2-7. 탄력적 IP

EC2 → 탄력적 IP → 할당 → 작업 → **연결** → `intermate-prod` 인스턴스.
이 IP를 메모합니다 (이하 `<EIP>`). 인스턴스를 껐다 켜도 IP가 바뀌지 않습니다.

---

## 3. 가비아 DNS 설정

가비아 → My가비아 → 도메인 → `intermate.site` → **DNS 정보 → 도메인 연결 설정(DNS 관리)** → 레코드 수정

| 타입 | 호스트 | 값 | TTL |
|---|---|---|---|
| A | `api` | `<EIP>` | 600 |
| A | `@` | Vercel 이 안내하는 IP (6-4 단계에서 확인, 예: `216.198.79.1`) | 600 |
| CNAME | `www` | Vercel 이 안내하는 값 (예: `xxxxxxxx.vercel-dns-017.com.`) | 600 |

- `@`, `www` 레코드는 6단계에서 Vercel 이 보여주는 값을 그대로 넣습니다. 지금은 `api` 만 먼저 넣어도 됩니다.
- 가비아 CNAME 값은 끝에 `.` 을 붙이는 형식을 요구할 수 있습니다.
- 반영 확인 (로컬 PowerShell):

```powershell
nslookup api.intermate.site 8.8.8.8
```

`<EIP>` 가 나오면 다음 단계로 갑니다. 보통 수 분, 길면 1시간 걸립니다.

---

## 4. EC2 서버 세팅

### 4-1. 접속

```powershell
ssh -i C:\경로\intermate-key.pem ubuntu@<EIP>
```

Windows 에서 `UNPROTECTED PRIVATE KEY FILE` 오류가 나면 .pem 파일 권한을 본인만 읽게 바꿉니다.

```powershell
icacls C:\경로\intermate-key.pem /inheritance:r /grant:r "$($env:USERNAME):(R)"
```

### 4-2. 배포 파일 올리기 (로컬 PowerShell, backend 폴더에서)

```powershell
ssh -i C:\경로\intermate-key.pem ubuntu@<EIP> "mkdir -p ~/intermate"
```

```powershell
scp -i C:\경로\intermate-key.pem -r deploy/docker-compose.prod.yml deploy/nginx deploy/scripts deploy/.env.example scripts/local/interview-seed.sql ubuntu@<EIP>:~/intermate/
```

- 이 저장소는 `.gitattributes` 로 `.env.example`·`*.sh`·`*.yml`·`*.conf`·`*.sql` 을 LF 로 꺼냅니다.
  예전에 clone 해 둔 작업 사본이면 `git checkout -- deploy scripts` 로 다시 꺼낸 뒤 올립니다 (CRLF 면 `.env` 값 끝에 `\r` 이 붙어 깨짐)
- 퍼블릭 IP(탄력적 IP)를 씁니다. `172.31.x.x` 는 VPC 내부 주소라 집 PC 에서 접속할 수 없습니다

GitHub Actions 는 이미지만 교체합니다. **`docker-compose.prod.yml`·`nginx/`·`scripts/` 를 바꾸면 위 scp 명령으로 직접 다시 올리고** 서버에서 `docker compose -f docker-compose.prod.yml up -d` 를 실행합니다 (`.env` 는 덮어쓰지 않음).

### 4-3. 서버 초기 설정 (EC2 에서)

```bash
bash ~/intermate/scripts/setup-ec2.sh
exit        # docker 그룹 적용을 위해 재접속
```

재접속 후 확인:

```bash
docker ps                 # 오류 없이 빈 목록
docker compose version
aws sts get-caller-identity   # IntermateEc2Role 이 보이면 IAM 역할 연결 OK
free -h                   # Swap 2.0Gi
```

### 4-4. 운영 `.env` 작성 (EC2 에서)

```bash
cd ~/intermate
cp .env.example .env
chmod 600 .env
openssl rand -hex 24                     # MYSQL_PASSWORD 용
openssl rand -hex 24                     # MYSQL_ROOT_PASSWORD 용
openssl rand -base64 64 | tr -d '\n'; echo   # JWT_SECRET 용
nano .env
```

채울 값: `CERTBOT_EMAIL`, `ECR_REGISTRY`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `OPENAI_API_KEY`,
`MAIL_USERNAME`, `MAIL_PASSWORD`, 소셜 로그인 6개.

- `ECR_REGISTRY` 는 **레지스트리 주소만** 씁니다 (`<계정ID>.dkr.ecr.ap-northeast-2.amazonaws.com`).
  ECR 콘솔의 리포지토리 URI 를 통째로 넣으면 `.../intermate-backend/intermate-backend:latest: not found` 로 배포가 실패합니다
- **JWT_SECRET 은 로컬과 다른 새 값**을 씁니다.
- 값에 `$` 가 들어가면 docker compose 가 변수로 해석하므로 쓰지 않습니다 (위 명령으로 만든 값은 안전).
- `.env` 는 서버에만 둡니다. git·채팅·문서에 붙여넣지 않습니다.
- vim 으로 편집하다 창을 그냥 닫으면 `.env.swp` 가 남아 다음에 경고가 뜹니다. 끝낼 때는 `Esc` → `:wq`

다 채웠는지 확인 (빈 항목만 출력, 값은 출력하지 않음):

```bash
grep -E '^[A-Z_]+=$' .env
```

### 4-5. HTTPS 인증서 발급 (EC2 에서)

3단계의 `api` A 레코드가 반영된 뒤 실행합니다.

```bash
bash ~/intermate/scripts/init-letsencrypt.sh --staging   # 먼저 테스트 발급으로 리허설 (선택)
rm -rf ~/intermate/certbot/conf/*                        # 테스트 발급을 했다면 지우고
bash ~/intermate/scripts/init-letsencrypt.sh             # 실제 발급
```

`발급 완료` 가 나오면 됩니다. 이후 갱신은 `certbot` 컨테이너가 12시간마다 자동으로 확인하고, Nginx 는 6시간마다 다시 읽습니다.

---

## 5. GitHub 설정과 첫 배포

### 5-1. Secrets 등록

backend 저장소 → Settings → Secrets and variables → Actions → **New repository secret**

| 이름 | 값 |
|---|---|
| `AWS_ROLE_ARN` | 2-3 에서 만든 역할 ARN (`arn:aws:iam::<ACCOUNT_ID>:role/GitHubActionsIntermateDeploy`) |
| `EC2_HOST` | `<EIP>` |
| `EC2_USER` | `ubuntu` |
| `EC2_SSH_KEY` | `intermate-key.pem` 파일 전체 내용 (`-----BEGIN ... KEY-----` 부터 끝 줄까지) |
| `EC2_DEPLOY_DIR` | `/home/ubuntu/intermate` |

`EC2_SSH_KEY` 는 웹에 붙여넣다 줄이 빠지기 쉬우므로 파일에서 바로 등록하는 것이 안전합니다 (줄이 빠지면 `ssh.ParsePrivateKey: ssh: no key found`).

```powershell
cmd /c "gh secret set EC2_SSH_KEY -R ai-dev-interview-coach/backend < C:\경로\intermate-key.pem"
```

### 5-2. 브랜치 보호 (권장)

Settings → Branches → `main` 규칙: PR 필수, 상태 체크 `Backend CI/CD / test` 통과 필수.
`develop` 도 같은 규칙을 걸면 깨진 코드가 main 으로 가지 않습니다.

### 5-3. 배포 흐름

```
feature/* ──PR──► develop   : test 만 실행
develop  ──PR──► main      : test 만 실행 → 머지(main 푸시)되면 deploy 실행
deploy   = OIDC 로 AWS 로그인 → docker build·ECR 푸시(:커밋SHA, :latest)
           → SSH(EC2): ECR 로그인 → compose pull app → compose up -d (app healthy 대기) → 이미지 정리
           → https 스모크 테스트
수동 실행(Run workflow) : test 만 실행 (배포는 main 푸시에서만)
```

### 5-4. 첫 배포

1. develop → main PR 을 만들어 머지합니다.
2. Actions 탭 → **Backend CI/CD** 에서 `test` → `deploy` 가 모두 초록색인지 확인합니다.
3. 서버에서 상태 확인:

```bash
cd ~/intermate
docker compose -f docker-compose.prod.yml ps        # app 이 (healthy)
docker compose -f docker-compose.prod.yml logs -f app
```

4. `curl -i "https://api.intermate.site/api/boards?boardType=INFO&size=1"` 가 `200` 이면 백엔드 배포 완료입니다. (운영은 Swagger 를 끄므로 `/swagger-ui/index.html` 은 404 가 정상입니다)

### 5-5. 면접 질문 데이터 넣기 (최초 1회)

첫 기동 때 Flyway 가 `V1__init.sql` 로 테이블을 만든 뒤 실행합니다. 여러 번 실행해도 중복되지 않습니다.

```bash
cd ~/intermate
sed -i 's/\r$//' interview-seed.sql   # Windows 에서 올린 파일이면 CRLF 정리
docker exec -i intermate-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < interview-seed.sql
```

### 5-6. DB 스키마 변경 (Flyway)

| 환경 | 스키마 관리 |
|---|---|
| local | `ddl-auto: update` (지금처럼), Flyway 꺼짐 |
| 테스트 | `ddl-auto: update`. 단 `FlywaySchemaValidationTest` 만 Flyway + validate |
| prod | **Flyway 가 스키마를 만들고 바꿈**, Hibernate 는 `validate` 만 |

엔티티를 바꾸는 PR 에는 마이그레이션 파일을 **반드시 함께** 넣습니다.

1. `src/main/resources/db/migration/V{다음 번호}__설명.sql` 추가 (예: `V2__add_member_profile_image.sql`)
   - 버전은 겹치면 안 되므로 develop 최신 번호를 확인하고 정합니다. 동시에 두 PR 이 같은 번호를 쓰면 나중 PR 의 번호를 올립니다
2. `./gradlew test` → `FlywaySchemaValidationTest` 가 엔티티와 마이그레이션이 맞는지 확인합니다 (Docker 필요)
   - 테이블·컬럼·타입만 비교합니다. **인덱스·유니크 제약은 비교하지 않으므로** 직접 챙깁니다
3. main 에 머지되면 앱이 기동하면서 Flyway 가 새 파일만 적용합니다 (`flyway_schema_history` 테이블에 기록)

규칙

- **이미 운영에 적용된 V 파일은 절대 수정하지 않습니다.** 체크섬이 달라져 앱이 기동을 거부합니다. 고칠 게 있으면 새 V 파일로 고칩니다
- enum 필드(`@Enumerated(STRING)`)는 MySQL `enum(...)` 컬럼입니다. **enum 상수를 추가하면** `alter table ... modify column ... enum(...)` 마이그레이션이 필요합니다
- 컬럼 삭제·이름 변경처럼 되돌리기 어려운 변경은 배포 전에 9단계 "DB 백업 / 복원" 으로 백업을 먼저 받습니다
- 마이그레이션 SQL 초안이 필요하면 엔티티 변경 후 로컬 DB 와 Hibernate 가 만든 DDL 을 비교해 작성합니다 (`spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=create`)

---

## 6. 프론트엔드 (Vercel)

**Vercel Hobby(무료) 플랜은 GitHub 조직 저장소를 Git 으로 연결할 수 없습니다.** 그래서 Vercel 과 Git 을 연결하지 않고,
frontend 저장소의 GitHub Actions(`.github/workflows/ci-cd.yml`)가 Vercel CLI + 토큰으로 배포합니다 (백엔드와 같은 흐름).

```
PR → main, 수동 실행 : npm ci → npm run build (빌드 확인)
main 푸시            : build → vercel pull → vercel build --prod → vercel deploy --prebuilt --prod
```

### 6-1. Vercel 프로젝트 만들기 (로컬, Git 연결 없이)

frontend 폴더에서:

```powershell
npx vercel login
```

```powershell
npx vercel link
```

| 질문 | 답 |
|---|---|
| Which project? | **Create a new project** |
| Name | `intermate` |
| Connect this Git repository ...? | **N** (연결하면 조직 저장소 제한에 걸림) |
| Code directory | `./` |
| Modify settings? | **N** (Vite 자동 인식) |

끝나면 `.vercel/project.json` 이 생깁니다 (`.gitignore` 대상, 커밋하지 않음). 안의 `orgId`, `projectId` 를 6-3 에서 씁니다.

### 6-2. Vercel 프로젝트 설정 (대시보드)

- Settings → **Environment Variables**: `VITE_API_BASE_URL` = `https://api.intermate.site`, Environment **Production**, Type **Config**
  - `VITE_` 값은 빌드 결과 JS 에 그대로 들어가 공개되므로 비밀값이 아닙니다.
    **Secret(민감) 타입으로 두면 `vercel pull` 로 값을 받지 못해** 빌드된 앱이 `http://localhost:8080` 을 호출합니다
  - 값을 바꾸면 frontend main 에 다시 배포해야 반영됩니다 (Actions → Frontend CI/CD 재실행)
- 계정 Settings → **Tokens** → 토큰 발급 (만든 직후 한 번만 보임)

### 6-3. frontend 저장소 Secrets

| 이름 | 값 |
|---|---|
| `VERCEL_TOKEN` | 6-2 에서 발급한 토큰 |
| `VERCEL_ORG_ID` | `.vercel/project.json` 의 `orgId` |
| `VERCEL_PROJECT_ID` | `.vercel/project.json` 의 `projectId` |

이후 frontend main 에 머지하면 배포됩니다.

### 6-4. 도메인 연결

1. Vercel 프로젝트 → Settings → **Domains** → `intermate.site` 추가 (www 도 함께 추가)
2. **`intermate.site` = Production, `www.intermate.site` → 308 Redirect → `intermate.site`** 로 맞춥니다
   - 기본값이 반대(`intermate.site` → www)로 잡힐 수 있습니다. 서버 `.env` 의 `FRONTEND_URL` 이 `https://intermate.site` 이므로 apex 가 대표 주소여야 합니다
3. Vercel 이 보여주는 값을 가비아에 입력 (프로젝트마다 값이 다름)

   | 타입 | 호스트 | 값 (예) |
   |---|---|---|
   | A | `@` | `216.198.79.1` |
   | CNAME | `www` | `xxxxxxxx.vercel-dns-017.com.` |

   `@`·`www` 에 가비아 기본(파킹) 레코드가 있으면 지웁니다. `api` A 레코드는 그대로 둡니다
4. 두 도메인이 `Valid Configuration` 이 되면 HTTPS 인증서도 자동 발급됩니다

> 배포마다 생기는 고유 주소(`intermate-xxxx-....vercel.app`)는 Vercel 의 Deployment Protection 때문에 로그인한 팀원만 볼 수 있습니다 (302 → Vercel 로그인).
> 사용자는 `intermate.site` 로 접속합니다. 쿠키·CORS 도 이 도메인 기준입니다.

---

## 7. 외부 서비스 콘솔 수정

백엔드는 Nginx 뒤에서 `forward-headers-strategy: native` 로 원래 주소를 알기 때문에,
OAuth 콜백 주소가 `https://api.intermate.site/login/oauth2/code/{provider}` 로 만들어집니다. 각 콘솔에 **정확히** 등록합니다.

| 서비스 | 위치 | 등록할 값 |
|---|---|---|
| Google | Google Cloud Console → API 및 서비스 → 사용자 인증 정보 → OAuth 클라이언트 | 승인된 리디렉션 URI: `https://api.intermate.site/login/oauth2/code/google` |
| Google | OAuth 동의 화면 | 게시 상태를 **프로덕션**으로 (테스트 상태면 등록된 테스트 사용자만 로그인 가능), 승인된 도메인 `intermate.site` |
| Kakao | Kakao Developers → 내 애플리케이션 → 앱 → 플랫폼 키 / 카카오 로그인 | Redirect URI: `https://api.intermate.site/login/oauth2/code/kakao`, 웹 플랫폼 사이트 도메인: `https://intermate.site`, `https://api.intermate.site` |
| Naver | Naver Developers → 내 애플리케이션 → API 설정 | 서비스 URL `https://intermate.site`, Callback URL `https://api.intermate.site/login/oauth2/code/naver`. 다른 사람이 로그인하려면 **검수 요청** 필요 (전까지는 멤버로 등록한 계정만 가능) |
| Gmail | Google 계정 → 보안 → 2단계 인증 → 앱 비밀번호 | 운영용 앱 비밀번호를 새로 발급해 `MAIL_PASSWORD` 에 입력 |
| OpenAI | platform.openai.com → Limits | 월 사용 한도(Usage limit)를 걸어 키 유출 시 피해를 제한 |

로컬 개발용 `http://localhost:8080/...` 리디렉션 URI 는 지우지 말고 함께 둡니다.

---

## 8. 배포 확인 체크리스트

- [ ] `http://api.intermate.site` → `https://` 로 리다이렉트
- [ ] `https://api.intermate.site/api/boards?boardType=INFO&size=1` 가 200, 자물쇠 아이콘 정상
- [ ] `https://api.intermate.site/swagger-ui/index.html`, `/v3/api-docs` 는 404 (운영 Swagger 비활성화)
- [ ] `https://<EIP>` 직접 접속은 연결 거부 (IP 스캔 차단)
- [ ] `https://intermate.site` 접속, `/mypage` 에서 새로고침해도 404 아님
- [ ] `https://www.intermate.site` → `https://intermate.site` 리다이렉트
- [ ] 이메일 회원가입: 인증 메일 수신 (Gmail SMTP)
- [ ] 로그인 후 새로고침해도 로그인 유지 (Refresh Token 쿠키 → `/api/auth/reissue`)
- [ ] Google / Kakao / Naver 로그인 후 `intermate.site` 로 돌아와 로그인 상태
- [ ] 면접 시작 → 답변 → 채점 결과 (OpenAI 호출)
- [ ] 음성 입력(Browser STT): Chrome 에서 마이크 권한 요청이 뜸 (HTTPS 에서만 동작)
- [ ] 브라우저 개발자 도구 콘솔에 CORS 오류 없음

---

## 9. 운영

```bash
cd ~/intermate
C="docker compose -f docker-compose.prod.yml"

$C ps                          # 상태
$C logs -f --tail 200 app      # 앱 로그
$C logs --tail 100 nginx       # 접근·오류 로그
$C restart app                 # 앱만 재시작 (.env 를 바꿨다면 restart 가 아니라 up -d)
$C up -d                       # .env 변경 반영
```

### 롤백

ECR 에 최근 10개 이미지가 커밋 SHA 태그로 남아 있습니다. 서버에서 이전 커밋 SHA 로 app 만 다시 띄웁니다.

```bash
cd ~/intermate
aws ecr get-login-password --region ap-northeast-2 | docker login --username AWS --password-stdin <ECR_REGISTRY>
IMAGE_TAG=<이전 커밋 SHA 40자리> docker compose -f docker-compose.prod.yml up -d app
```

다음 main 배포 때 다시 `:latest` 로 돌아갑니다. 근본 수정은 main 에 revert 커밋을 머지하는 것입니다.

### DB 백업 / 복원

```bash
# 백업 (서버)
docker exec intermate-mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines "$MYSQL_DATABASE"' | gzip > ~/backup-$(date +%F).sql.gz

# 복원
gunzip -c ~/backup-YYYY-MM-DD.sql.gz | docker exec -i intermate-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
```

매일 자동 백업은 `crontab -e` 에 `0 3 * * * <위 백업 명령>` 을 넣고, 주기적으로 S3 나 로컬 PC 로 옮겨 둡니다.
EC2 볼륨 자체는 Data Lifecycle Manager 로 EBS 스냅샷을 걸어 두면 더 안전합니다.

> MySQL 데이터는 Docker 볼륨 `intermate_mysql-data` 에 있습니다. `docker compose down -v` 는 **DB 를 지우므로** 절대 쓰지 않습니다.

### 로컬 PC 에서 운영 DB 보기 (SSH 터널)

MySQL 은 서버의 `127.0.0.1:3306` 에만 열려 있습니다.

```powershell
ssh -i C:\경로\intermate-key.pem -N -L 13306:127.0.0.1:3306 ubuntu@<EIP>
```

터널을 켠 채로 DBeaver/Workbench 에서 `localhost:13306`, 사용자 `intermate` 로 접속합니다.

---

## 10. 트러블슈팅

| 증상 | 원인 · 해결 |
|---|---|
| deploy job 의 `configure-aws-credentials` 실패 (`Not authorized to perform sts:AssumeRoleWithWebIdentity`) | 신뢰 정책의 `sub` 가 실제 토큰과 다름 (불변 식별자 형식, 2-3 참고) 또는 OIDC 공급자 미등록 |
| `ssh.ParsePrivateKey: ssh: no key found` | `EC2_SSH_KEY` 내용이 잘림 → 5-1 의 `gh secret set` 명령으로 파일에서 다시 등록 |
| `.../intermate-backend/intermate-backend:latest: not found` | 서버 `.env` 의 `ECR_REGISTRY` 에 리포지토리 이름까지 넣음 → 레지스트리 주소만 남김 |
| `no space left on device` | EBS 볼륨이 작음 (기본 8GB). EC2 → 볼륨 수정으로 30GB 로 늘린 뒤 `sudo growpart /dev/nvme0n1 1 && sudo resize2fs /dev/nvme0n1p1`, `docker system prune -f` |
| 스크립트가 `DNS 가 아직 반영되지 않았습니다` 인데 `getent hosts` 는 성공 | `.env` 가 CRLF → `sed -i 's/\r$//' .env` (최신 `init-letsencrypt.sh` 는 자동 정리) |
| `Deploy on EC2` 단계의 ECR 로그인 실패 | EC2 에 `IntermateEc2Role` 이 연결되지 않음 → EC2 → 작업 → 보안 → IAM 역할 수정 |
| `ssh-keyscan` / SSH 타임아웃 | 보안 그룹 22 포트, `EC2_HOST` 값 확인 |
| app 이 healthy 가 안 됨 | `$C logs app`. 대부분 `.env` 누락 (`FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET` 은 기본값이 없어 기동 실패) |
| `Schema validation: missing column ...` | 엔티티를 바꿨는데 마이그레이션이 없음 → 새 `V{n}__*.sql` 추가 후 재배포 |
| `Validate failed: Migration checksum mismatch` | 이미 적용된 V 파일을 수정함 → 파일을 원래대로 되돌리고 변경은 새 V 파일로 |
| `Migration V{n} failed` | SQL 오류. MySQL 은 DDL 이 롤백되지 않아 일부만 적용됐을 수 있음. `flyway_schema_history` 의 실패 행과 실제 테이블 상태를 확인해 수동 정리 후 재배포 |
| 시드 실행 시 `ERROR 1267 ... Illegal mix of collations (utf8mb4_unicode_ci,IMPLICIT) and (utf8mb4_0900_ai_ci,IMPLICIT)` | 테이블(`utf8mb4_unicode_ci`)과 접속 기본값(`utf8mb4_0900_ai_ci`)이 다름 → `SET NAMES utf8mb4;` 다음 줄에 `SET collation_connection = @@collation_database;` (최신 `interview-seed.sql` 은 반영됨). 트랜잭션이라 실패한 실행은 아무것도 남기지 않음 |
| 502 Bad Gateway | app 컨테이너가 죽었거나 기동 중. `$C ps`, `$C logs app` |
| 504 Gateway Timeout | AI 채점이 180초 초과. `api.conf` 의 `proxy_read_timeout` 확인 |
| 소셜 로그인 `redirect_uri_mismatch` / KOE006 | 콘솔에 운영 Redirect URI 를 추가하지 않았거나 한 글자라도 다름 (7단계). 백엔드가 보내는 값 확인: `curl -s -o /dev/null -w '%{redirect_url}' https://api.intermate.site/oauth2/authorization/google` |
| Vercel 에서 Deploy 버튼이 비활성 / Pro 업그레이드 안내 | Hobby 플랜의 조직 저장소 제한 → 6단계의 CLI 배포 방식 사용 |
| 로그인 후 새로고침하면 로그아웃됨 | `intermate.site` 가 아닌 `*.vercel.app` 으로 접속 중이거나, 프론트 요청에 `credentials: 'include'` 누락 |
| CORS 오류 | `.env` 의 `CORS_ALLOWED_ORIGINS` 에 브라우저 주소가 정확히 있는지 (끝 `/` 없음, `https`). 바꾼 뒤 `$C up -d` |
| 인증서 발급 실패 | DNS 미반영 또는 80 포트 막힘. `nslookup api.intermate.site 8.8.8.8` |
| 메모리 부족으로 컨테이너가 죽음 | `free -h`, `docker stats`. t3.small 미만이면 인스턴스 유형 상향 |

---

## 다음에 고려할 것

- Vercel Preview 배포 주소는 CORS 에 없어서 API 호출이 막힙니다 (의도된 동작)
