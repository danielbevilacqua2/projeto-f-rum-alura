# =============================================================================
# Stage 1: Build (JDK 25 + Maven)
# =============================================================================
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /build

RUN apt-get update \
    && apt-get install -y --no-install-recommends maven \
    && rm -rf /var/lib/apt/lists/*

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# =============================================================================
# Stage 2: Runtime (JRE 25 non-root)
# =============================================================================
FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system forumhub \
    && useradd --system --gid forumhub --home /app --shell /usr/sbin/nologin forumhub

COPY --from=builder --chown=forumhub:forumhub /build/target/forumhub-*.jar /app/app.jar

USER forumhub

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
