# syntax=docker/dockerfile:1
# Build stage: Maven wrapper, dependencies cached in their own layer.
FROM eclipse-temurin:21.0.12_8-jdk-noble AS build
WORKDIR /build
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Git on Windows may also turn line endings into CRLF.
RUN sed -i 's/[[:cntrl:]]$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -DskipTests package && mv target/*.jar app.jar

# Run stage: JRE only, non-root, just the jar.
FROM eclipse-temurin:21.0.12_8-jre-noble
RUN useradd --system --uid 10001 --no-create-home courseman
WORKDIR /app
COPY --from=build --chown=courseman:courseman /build/app.jar app.jar
USER courseman
EXPOSE 8080
# Small instance defaults. Override with the JAVA_OPTS environment variable.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
# Render sets PORT; application.yml reads it (server.port: ${PORT:8080}).
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
