# Multi-stage build for LetMeCook Java Spring Boot backend
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

COPY --from=build /app/target/letmecook-backend-1.0.0.jar app.jar
COPY data ./data

EXPOSE 8000
ENTRYPOINT ["java", "-jar", "app.jar"]
