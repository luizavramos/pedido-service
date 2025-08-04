# Build stage
FROM maven:3.9.6-amazoncorretto-21 AS build
WORKDIR /app

# Copy pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build
COPY src ./src
RUN mvn clean package -DskipTests -Dmaven.compiler.source=21 -Dmaven.compiler.target=21

# Runtime stage
FROM amazoncorretto:21-alpine
WORKDIR /app

# Install curl for health checks
RUN apk --no-cache add curl

# Create non-root user
RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

# Copy jar from build stage
COPY --from=build /app/target/pedido-service-*.jar app.jar

# Change ownership to non-root user
RUN chown -R appuser:appgroup /app
USER appuser

# Environment variables
ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-Xmx512m -Xms256m"
ENV SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/pedido_db
ENV SPRING_DATASOURCE_USERNAME=pedido_user
ENV SPRING_DATASOURCE_PASSWORD=pedido_pass
ENV SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092
ENV SERVICES_ESTOQUE_URL=http://estoque-service:8082
ENV SERVICES_PAGAMENTO_URL=http://pagamento-service:8085

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=5 \
    CMD curl -f http://localhost:8084/actuator/health || exit 1

EXPOSE 8084
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
