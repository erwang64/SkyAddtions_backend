# Stage 1: Build with JDK 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B

# Stage 2: Production JRE 21 runtime (Coolify-ready)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache su-exec curl \
    && addgroup -S skygroup && adduser -S skyuser -G skygroup \
    && mkdir -p /app/uploads && chown -R skyuser:skygroup /app

COPY --from=build /workspace/target/*.jar /app/app.jar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 \
  CMD curl -fsS http://localhost:8080/api/health || exit 1

# Fix Coolify mounted volume ownership on /app/uploads before dropping root privileges
ENTRYPOINT ["sh", "-c", "mkdir -p /app/uploads && chown -R skyuser:skygroup /app/uploads && exec su-exec skyuser java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -jar /app/app.jar"]
