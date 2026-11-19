# Image for hosted demo deploys (Render). Local development still uses docker-compose.yml
# for Postgres/Redis only and runs the app from Maven.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# maven.test.skip also skips test compilation (build-helper adds src/main to the test sources).
RUN mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 1001 app
WORKDIR /app
COPY --from=build /workspace/target/manufacturing-*.jar app.jar
USER app
EXPOSE 8080
# Sized for a 512 MB instance (measured 2026-11-19: ~480-510 MB resident after startup and a
# pass over every list endpoint on an empty DB). Override JAVA_TOOL_OPTIONS on a larger host.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50 -XX:+UseSerialGC -Xss512k -XX:ReservedCodeCacheSize=48m -XX:MaxMetaspaceSize=200m -XX:TieredStopAtLevel=1" \
    MALLOC_ARENA_MAX=2
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
