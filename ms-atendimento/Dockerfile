FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl ms-atendimento -am package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --no-create-home spring
COPY --from=build /build/ms-atendimento/target/ms-atendimento-*.jar app.jar
USER spring
ENV TZ=America/Sao_Paulo \
    SERVER_PORT=8083
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
