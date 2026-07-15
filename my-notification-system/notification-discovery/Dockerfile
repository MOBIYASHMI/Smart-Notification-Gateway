# ===========================
# 1️⃣ Build Stage
# ===========================
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
RUN mvn -q dependency:go-offline

COPY src ./src

RUN mvn -q clean package -DskipTests


# ===========================
# 2️⃣ Runtime Stage
# ===========================
FROM eclipse-temurin:21-jre

# curl is used by the Docker Compose healthcheck to probe /actuator/health
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8761

ENTRYPOINT ["java", "-jar", "app.jar"]
