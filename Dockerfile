FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /build

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --create-home app

ENV TZ=America/Sao_Paulo

WORKDIR /app

COPY --from=build --chown=app:app /build/target/assistente-financeiro-backend-*.jar /app/app.jar

USER app

EXPOSE 8080 9090

HEALTHCHECK --interval=10s --timeout=5s --retries=12 --start-period=30s \
    CMD curl -fsS http://localhost:8080/openapi || exit 1

ENTRYPOINT ["java", "-Duser.timezone=America/Sao_Paulo", "-jar", "/app/app.jar"]
