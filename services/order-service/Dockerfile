# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# Leverage Docker layer caching for dependencies
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true

COPY src ./src
RUN mvn -B -DskipTests package && \
    mv target/order-service.jar target/app.jar

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-alpine AS runtime

RUN addgroup -S shopflow && adduser -S shopflow -G shopflow
WORKDIR /app

COPY --from=build /workspace/target/app.jar ./app.jar

RUN apk add --no-cache curl
USER shopflow

ENV JAVA_OPTS=""
EXPOSE 8083

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
    CMD curl -f http://localhost:8083/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
