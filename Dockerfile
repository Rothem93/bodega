# syntax=docker/dockerfile:1.7
# Imagen de producción: el frontend Angular dentro del jar de Spring Boot (perfil prod, PostgreSQL).
#   docker build -t bodega .
# Detrás de un proxy que inspecciona TLS, pasar su CA (PEM) como secreto para npm y Maven:
#   docker build --secret id=ca,src=/ruta/ca.pem -t bodega .

FROM node:22-alpine AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=secret,id=ca,required=false --mount=type=cache,target=/root/.npm \
    if [ -s /run/secrets/ca ]; then export NODE_EXTRA_CA_CERTS=/run/secrets/ca; fi; \
    npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npx ng build

FROM eclipse-temurin:25-jdk AS backend
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
COPY --from=frontend /frontend/dist/bodega-frontend/browser frontend/dist/bodega-frontend/browser
RUN --mount=type=secret,id=ca,required=false --mount=type=cache,target=/root/.m2 \
    if [ -s /run/secrets/ca ]; then \
      cd /tmp && awk 'BEGIN{n=0} /BEGIN CERT/{n++} {print > ("ca-" n ".pem")}' /run/secrets/ca && \
      for f in ca-*.pem; do keytool -importcert -noprompt -cacerts -storepass changeit -alias "proxy-$f" -file "$f"; done && \
      cd /app; \
    fi; \
    chmod +x mvnw && ./mvnw -B -q -DskipTests package && cp target/bodega-*.jar /app/bodega.jar

FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S bodega && adduser -S -G bodega bodega
WORKDIR /app
COPY --from=backend /app/bodega.jar bodega.jar
USER bodega
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/bodega.jar"]
