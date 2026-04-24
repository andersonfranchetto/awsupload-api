# ==================== MULTI-STAGE BUILD ====================
# Stage 1: Build da aplicação
FROM maven:3.9-eclipse-temurin-21-alpine AS build

# Metadados da imagem
LABEL maintainer="anderson.franchetto@gmail.com"
LABEL application="mydocs-awsupload-api"
LABEL version="1.0"
LABEL description="API de upload de documentos para AWS S3"

# Define o diretório de trabalho
WORKDIR /app

# Copia apenas os arquivos de dependências primeiro (cache layer)
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .

# Copia settings.xml gerado no GitHub Actions
COPY --chown=root:root settings.xml /root/.m2/settings.xml

# Baixa as dependências (camada cacheável)
RUN mvn dependency:go-offline -B

# Copia o código fonte
COPY src ./src

# Compila a aplicação pulando os testes
RUN mvn clean package -DskipTests -B

# ==================== Stage 2: Runtime ====================
FROM eclipse-temurin:21-jre-alpine

# Instalando apenas o necessário e limpando cache
RUN apk add --no-cache curl tzdata \
    && addgroup -S spring && adduser -S spring -G spring

ENV TZ=America/Sao_Paulo
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar
RUN chown -R spring:spring /app

USER spring:spring

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+TieredCompilation -XX:TieredStopAtLevel=1"

# Healthcheck usando 127.0.0.1 para evitar problemas de resolução de nomes
HEALTHCHECK --interval=60s --timeout=10s --start-period=120s --retries=3 \
    CMD curl -f http://127.0.0.1:${SERVER_PORT:-8082}/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]