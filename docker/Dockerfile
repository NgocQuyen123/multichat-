# ═══════════════════════════════════════════════════════════
#  MultiChat Server – Dockerfile (WebSocket Edition)
#  Tương thích: Docker, Render, GCP, VPS
# ═══════════════════════════════════════════════════════════

# ── Stage 1: Build với Maven ────────────────────────────────
FROM maven:3.9-eclipse-temurin-11 AS builder

WORKDIR /build

# Copy POM files trước (cache layer khi code thay đổi)
COPY pom.xml .
COPY common/pom.xml    common/
COPY server-core/pom.xml server-core/
COPY client-ui/pom.xml   client-ui/
COPY admin-ui/pom.xml    admin-ui/

# Download dependencies (cached nếu POM không thay đổi)
RUN mvn dependency:go-offline -pl common,server-core --also-make -q

# Copy source code
COPY common/src    common/src
COPY server-core/src server-core/src

# Build chỉ server-core (và dependency common)
RUN mvn clean package -DskipTests -pl common,server-core --also-make -q

# ── Stage 2: Chạy với JRE slim ─────────────────────────────
FROM eclipse-temurin:11-jre-alpine

WORKDIR /app

COPY --from=builder /build/server-core/target/server-core-1.0.0-jar-with-dependencies.jar server.jar

# PORT sẽ được inject bởi Render/GCP/Docker-run
# Không hardcode – đọc từ env var trong Server.java
ENV PORT=8080

# Tối ưu JVM cho container nhỏ (256MB heap)
ENV JAVA_OPTS="-Xmx256m -Xms64m -XX:+UseContainerSupport"

EXPOSE $PORT

CMD ["sh", "-c", "java $JAVA_OPTS -jar server.jar"]
