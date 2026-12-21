#!/usr/bin/env bash
# Let's Encrypt 인증서 최초 발급 (서버에서 1회)
#   전제: 가비아 DNS 에 api.intermate.site → EC2 탄력적 IP 의 A 레코드가 반영되어 있고, 보안 그룹에서 80 포트가 열려 있다
#   사용: bash ~/intermate/scripts/init-letsencrypt.sh            (실제 발급)
#         bash ~/intermate/scripts/init-letsencrypt.sh --staging  (테스트 발급. 발급 횟수 제한에 걸리지 않음)
#   이후 갱신은 certbot 컨테이너가 자동으로 한다
set -euo pipefail
cd "$(dirname "$0")/.."

# Windows 에서 만든 .env 의 CRLF(\r)를 지우고 읽는다
read_env() { grep -E "^$1=" .env | tail -n1 | cut -d= -f2- | tr -d '\r'; }

[ -f .env ] || { echo ".env 가 없습니다. .env.example 을 복사해 값을 채우세요."; exit 1; }
if grep -q $'\r' .env; then
  sed -i 's/\r$//' .env
  echo "==> .env 의 Windows 줄바꿈(CRLF)을 LF 로 바꿨습니다"
fi
DOMAIN="$(read_env API_DOMAIN)"
EMAIL="$(read_env CERTBOT_EMAIL)"
[ -n "$DOMAIN" ] || { echo ".env 의 API_DOMAIN 이 비어 있습니다."; exit 1; }
[ -n "$EMAIL" ]  || { echo ".env 의 CERTBOT_EMAIL 이 비어 있습니다 (만료 알림 수신용)."; exit 1; }

STAGING_ARG=""
if [ "${1:-}" = "--staging" ]; then
  STAGING_ARG="--staging"
fi

if [ -d "certbot/conf/live/$DOMAIN" ] && [ -z "$STAGING_ARG" ]; then
  echo "이미 $DOMAIN 인증서가 있습니다. 다시 받으려면 certbot/conf 를 지운 뒤 실행하세요."
  exit 0
fi

echo "==> DNS 확인: $DOMAIN"
getent hosts "$DOMAIN" || { echo "DNS 가 아직 반영되지 않았습니다. 잠시 후 다시 시도하세요."; exit 1; }

COMPOSE="docker compose -f docker-compose.prod.yml"

# 80 포트를 certbot 이 직접 써야 하므로 Nginx 가 떠 있으면 잠시 멈춘다
$COMPOSE stop nginx 2>/dev/null || true

echo "==> 인증서 발급 (standalone)"
mkdir -p certbot/conf certbot/www
$COMPOSE run --rm --no-deps -p 80:80 --entrypoint certbot certbot \
  certonly --standalone $STAGING_ARG \
  --non-interactive --agree-tos --no-eff-email \
  -m "$EMAIL" -d "$DOMAIN"

echo
echo "발급 완료: certbot/conf/live/$DOMAIN/"
echo "이제 develop → main 머지(Backend CI/CD 워크플로)로 배포하거나, 이미지가 이미 ECR 에 있으면 아래로 기동하세요:"
echo "  $COMPOSE up -d"
