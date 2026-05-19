FROM maven:3.8.1-openjdk-17 as builder

WORKDIR /app

# Copy notification-service source and pom
COPY . .

# Build the notification-service
RUN mvn clean package -DskipTests -f pom.xml

# Runtime stage
FROM amazoncorretto:17

WORKDIR /app

# Copy built JAR from builder
COPY --from=builder /app/target/notification-service-1.0.0.jar app.jar

# Expose port
EXPOSE 8082

# Health check
HEALTHCHECK --interval=10s --timeout=5s --retries=5 \
  CMD curl -f http://localhost:8082/api/v1/notifications/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=docker", "app.jar"]

