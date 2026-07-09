# Stage 1: Build the application using Maven
FROM maven:3.9.6-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Copy the pom.xml and download project dependencies (cached unless changed)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy the source code and compile the application jar
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Create a minimal JRE runtime image
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy the generated JAR from the build stage
COPY --from=build /app/target/helpdesk-cloud-1.0.0.jar app.jar

# Create a non-root group and user for security hardening in the cloud
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Set file ownership to non-root user
RUN chown -R appuser:appgroup /app

# Switch to the non-root user
USER appuser

# Expose HTTP web server port (mappable by cloud container runners)
EXPOSE 8080

# Execute Spring Boot application with container-aware JVM memory optimization flags
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
