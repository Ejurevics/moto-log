# syntax=docker/dockerfile:1

# Estágio 1 (build): compila e empacota com o JDK completo.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

# Copia primeiro só o que define as dependências: enquanto o pom.xml não mudar,
# o Docker reaproveita esta camada e não baixa tudo de novo.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q dependency:go-offline

COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# Estágio 2 (runtime): só o JRE e o app, sem Maven, código-fonte nem JDK.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Roda sem root: se alguém explorar a aplicação, não ganha root no container.
RUN addgroup -S app && adduser -S app -G app

# Camadas da mais estável para a que mais muda: num rebuild só a última é refeita.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER app
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=40s --retries=5 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
