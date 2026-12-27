# Étape 1 : Build Maven avec JDK 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B

# Étape 2 : Runtime JRE 21 léger pour la production
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S skygroup && adduser -S skyuser -G skygroup \
    && mkdir -p /app/uploads && chown -R skyuser:skygroup /app

COPY --from=build /workspace/target/*.jar /app/app.jar

USER skyuser
EXPOSE 8080

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
