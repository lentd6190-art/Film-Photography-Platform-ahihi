# Build stage: Maven + Java 21
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace

# Copy Maven configuration first
COPY pom.xml .

# Copy Java source code and resources
COPY src ./src

# Compile, run tests and package the Spring Boot application
RUN mvn -B clean package

# Runtime stage: Java 21 JRE only
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the executable Spring Boot JAR
COPY --from=build /workspace/target/booking-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
