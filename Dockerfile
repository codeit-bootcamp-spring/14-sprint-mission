# ===== 1단계: 빌드 =====
FROM amazoncorretto:17 AS builder

RUN yum install -y findutils && yum clean all

WORKDIR /app

# Gradle 파일 먼저 복사 → 의존성 다운로드 (소스만 바뀌면 이 단계는 캐시 재사용)
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x ./gradlew && ./gradlew dependencies --no-daemon || true

# 소스 복사 → jar 빌드
COPY src ./src
RUN ./gradlew clean bootJar -x test --no-daemon
# ===== 2단계: 실행 =====
FROM amazoncorretto:17

WORKDIR /app

# 빌드 결과 jar만 가져옴 (버전 이름과 상관없이)
COPY --from=builder /app/build/libs/*.jar app.jar

ENV JVM_OPTS=""

EXPOSE 80

ENTRYPOINT ["sh", "-c", "exec java $JVM_OPTS -jar app.jar"]