# Build a partir da RAIZ do repositório (o pom pai fica lá):
#   docker build -f ms-atendimento/Dockerfile -t ms-atendimento .
# Ou, de dentro de ms-atendimento:  docker compose --profile app up -d --build

# ---------- build ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl ms-atendimento -am package -DskipTests

# ---------- runtime ----------
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --no-create-home spring
COPY --from=build /build/ms-atendimento/target/ms-atendimento-*.jar app.jar
USER spring
ENV TZ=America/Sao_Paulo \
    SERVER_PORT=8083
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
