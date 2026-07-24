FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY pom.xml .
COPY resume-ai-common/pom.xml resume-ai-common/pom.xml
COPY resume-ai-ai/pom.xml resume-ai-ai/pom.xml
COPY resume-ai-rag/pom.xml resume-ai-rag/pom.xml
COPY resume-ai-server/pom.xml resume-ai-server/pom.xml
COPY resume-ai-common/src resume-ai-common/src
COPY resume-ai-ai/src resume-ai-ai/src
COPY resume-ai-rag/src resume-ai-rag/src
COPY resume-ai-server/src resume-ai-server/src

RUN mvn -q -pl resume-ai-server -am -DskipTests package

FROM eclipse-temurin:17-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system resumeai \
    && useradd --system --gid resumeai --home-dir /app resumeai

WORKDIR /app
COPY --from=build /workspace/resume-ai-server/target/resume-ai-server-1.0.0.jar app.jar
RUN mkdir -p /app/data/uploads && chown -R resumeai:resumeai /app

USER resumeai
EXPOSE 8080 9090

HEALTHCHECK --interval=15s --timeout=5s --start-period=45s --retries=5 \
  CMD curl --fail --silent http://localhost:9090/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
