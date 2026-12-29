# Etapa 1: compilación con Java 21 LTS y Maven Wrapper
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -B dependency:go-offline || true

COPY src src
RUN ./mvnw -B package -DskipTests

# Etapa 2: runtime mínimo JRE 21 no-root
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN apk add --no-cache tzdata wget \
    && addgroup -S appgroup \
    && adduser -S appuser -G appgroup \
    && mkdir -p /app/uploads/novedades \
    && chown -R appuser:appgroup /app

WORKDIR /app
COPY --from=build --chown=appuser:appgroup /workspace/target/control-asistencia-*.jar /app/app.jar

ENV TZ=America/Bogota \
    APP_TIMEZONE=America/Bogota \
    UPLOADS_DIR=/app/uploads/novedades \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=35s --retries=5 \
  CMD sh -c 'wget -qO- "http://127.0.0.1:${PORT:-8080}/actuator/health" | grep -q "\"status\":\"UP\""' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
