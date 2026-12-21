#!/usr/bin/env bash
# EC2(Ubuntu 24.04) 최초 1회 설정: Docker + Compose, AWS CLI, 스왑, 시간대, 배포 폴더
#   사용: bash ~/intermate/scripts/setup-ec2.sh   (ubuntu 사용자로 실행, 내부에서 sudo 사용)
#   끝나면 한 번 로그아웃 후 다시 접속해야 docker 를 sudo 없이 쓸 수 있다
set -euo pipefail

echo "==> 패키지 업데이트"
sudo apt-get update -y
sudo apt-get upgrade -y
sudo apt-get install -y ca-certificates curl gnupg unzip

echo "==> 시간대 Asia/Seoul"
sudo timedatectl set-timezone Asia/Seoul

echo "==> Docker Engine + Compose 플러그인 (공식 apt 저장소)"
if ! command -v docker >/dev/null 2>&1; then
  sudo install -m 0755 -d /etc/apt/keyrings
  sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  sudo chmod a+r /etc/apt/keyrings/docker.asc
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}") stable" \
    | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
  sudo apt-get update -y
  sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER"

echo "==> AWS CLI v2 (ECR 로그인용. 자격 증명은 EC2 IAM 역할에서 자동으로 받는다)"
if ! command -v aws >/dev/null 2>&1; then
  sudo snap install aws-cli --classic
fi

echo "==> 스왑 2GB (빌드·JVM 기동 시 메모리 부족 방지)"
if ! sudo swapon --show | grep -q '/swapfile'; then
  sudo fallocate -l 2G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
  echo 'vm.swappiness=10' | sudo tee /etc/sysctl.d/99-swappiness.conf
  sudo sysctl --system > /dev/null
fi

echo "==> 배포 폴더"
mkdir -p ~/intermate/certbot/conf ~/intermate/certbot/www

echo
echo "완료. 로그아웃 후 다시 접속한 뒤 'docker ps' 가 sudo 없이 되는지 확인하세요."
