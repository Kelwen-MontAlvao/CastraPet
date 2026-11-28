# Build a partir da RAIZ do repositório (o front-end fica fora de backend/ e é empacotado no JAR).
# Imagens Red Hat (registry.redhat.io): requer `podman login registry.redhat.io` / `docker login registry.redhat.io`.
# Em produção, fixe as imagens por digest (@sha256:...) após verificar a assinatura.

FROM registry.redhat.io/ubi9/openjdk-21:latest AS build

# O usuário padrão da imagem (185) não é root; COPY --chown cria os diretórios com permissão de escrita.
COPY --chown=185:0 backend/pom.xml /tmp/src/backend/pom.xml
WORKDIR /tmp/src/backend
RUN mvn -B -q dependency:go-offline

COPY --chown=185:0 backend/src /tmp/src/backend/src
COPY --chown=185:0 assets /tmp/src/assets
COPY --chown=185:0 skeleton /tmp/src/skeleton
COPY --chown=185:0 styles /tmp/src/styles
COPY --chown=185:0 brain /tmp/src/brain
RUN mvn -B -q package -DskipTests

FROM registry.redhat.io/ubi9/openjdk-21-runtime:latest

WORKDIR /deployments
COPY --from=build --chown=185:0 /tmp/src/backend/target/castrapet.jar /deployments/castrapet.jar

# Usuário não-root
USER 185
EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "/deployments/castrapet.jar"]
