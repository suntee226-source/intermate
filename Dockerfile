# syntax=docker/dockerfile:1
# InterMate 백엔드 운영 이미지 (#배포)
#   빌드: docker build -t intermate-backend .
#   GitHub Actions(.github/workflows/ci-cd.yml)가 이 파일로 이미지를 만들어 Amazon ECR 에 올린다

# ---------- 1단계: 빌드 ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# 의존성만 먼저 받아 두면 소스만 바뀐 빌드에서는 이 레이어를 캐시로 재사용한다
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null 2>&1 || true

COPY src src
# 테스트는 CI(ci-cd.yml 의 test job)에서 이미 돌렸으므로 여기서는 건너뛴다
RUN ./gradlew bootJar -x test --no-daemon \
 && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} app.jar \;

# ---------- 2단계: 실행 ----------
FROM eclipse-temurin:21-jre

# curl: docker-compose 헬스체크(관리 포트 8081 /actuator/health)에 쓴다
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system spring \
 && useradd --system --gid spring --no-create-home spring

WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER spring

ENV TZ=Asia/Seoul \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Duser.timezone=Asia/Seoul"

# 8080: API (Nginx 만 접근), 8081: actuator 관리 포트 (외부 비공개)
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
