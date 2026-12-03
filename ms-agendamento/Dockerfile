# imagem do ms-agendamento. o build precisa do pom.xml da raiz, então roda a partir da PASTA RAIZ do repositório:
#   docker build -f ms-agendamento/Dockerfile -t clinical/ms-agendamento:latest .
# (o docker-compose.yml da raiz já faz isso: docker compose up -d --build)

# 1) compila e gera o .jar com o Java 25 da turma (os testes rodam no "mvn test"; aqui pulamos pra ser mais rápido)
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -q -pl ms-agendamento -am -DskipTests package

# 2) imagem final, só com o Java e o .jar. o curl é usado pelo healthcheck do docker-compose.yml da raiz
FROM eclipse-temurin:25-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --no-create-home app
WORKDIR /app
COPY --from=build /workspace/ms-agendamento/target/ms-agendamento-*.jar app.jar
USER app
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
