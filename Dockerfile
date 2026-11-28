
# Etapa 1: compilação com Maven e Java 21
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace/backend

COPY backend/pom.xml ./pom.xml

RUN mvn -B -q dependency:go-offline

# Código do backend
COPY backend/src ./src

# Arquivos do frontend
COPY assets /workspace/assets
COPY skeleton /workspace/skeleton
COPY styles /workspace/styles
COPY brain /workspace/brain

# Gera o JAR com o frontend empacotado
RUN mvn -B -q clean package -DskipTests

# Etapa 2: execução
FROM eclipse-temurin:21-jre-jammy

RUN groupadd --system app \
    && useradd --system --uid 10001 --gid app --home-dir /app app

WORKDIR /app

COPY --from=build --chown=10001:app /workspace/backend/target/castrapet.jar /app/castrapet.jar

USER 10001

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "/app/castrapet.jar"]
