# Jenkins 테스트와 빌드/실행 JDK의 주 버전을 동일하게 유지한다.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle
COPY src src
RUN sh gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre
# Apply available distribution fixes even when the upstream JRE image has not
# been rebuilt yet. Keep the JRE major version and application dependencies.
RUN apt-get update \
    && apt-get upgrade -y --no-install-recommends \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
# wildcard 대신 실행 가능한 bootJar만 복사한다.
COPY --from=build /app/build/libs/app.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
