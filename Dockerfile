# ---------------------------------------------------------
# StudyNotify — Dockerfile estágio único (JRE apenas)
# ---------------------------------------------------------
# Build/running: docker build -t studynotify . / docker run -p 8080:8080 studynotify
# Para servir o frontend estático, monte a pasta dist:
#   docker run -p 8080:8080 -v ./frontend/dist:/app/frontend/dist studynotify
# Ou passeie as variaveis de ambiente via -e (ex.: SPRING_PROFILES_ACTIVE=prod)
# ---------------------------------------------------------
FROM eclipse-temurin:17-jre-focal AS builder

# Define working directory
WORKDIR /app

# Copia o jar gerado por `mvn clean package`
# O jar tem o nome StudyNotify-1.0-SNAPSHOT.jar (padrão do Spring Boot)
COPY target/StudyNotify-1.0-SNAPSHOT.jar app.jar

# Runtime
ENTRYPOINT ["java","-jar","/app.jar"]

# Expor porta do Spring Boot
EXPOSE 8080

# Observações:
# - Variaveis de ambiente (SPRING_PROFILES_ACTIVE, DB_URL, MAIL_USERNAME, etc.)
#   sao resolvidas pelo Spring a partir do sistema/container.
# - Em producao, recomenda-se definir -e SPRING_PROFILES_ACTIVE=prod e
#   apontar DB_URL para PostgreSQL.
# - Para servir o frontend estatico gerado por `npm run build` em ./frontend/dist/,
#   monte o volume: -v ./frontend/dist:/app/frontend/dist
#   ou ajuste spring.web.resources.static-locations no application.properties.