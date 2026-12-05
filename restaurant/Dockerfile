# syntax=docker/dockerfile:1
# =====================================================================
# Многоэтапная сборка «Вкус Италии»
#   1) build   — JDK 21 + Maven Wrapper, зависимости кэшируются;
#   2) runtime — только JRE 21, непривилегированный пользователь.
# =====================================================================

# ---------- Этап 1: сборка ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Сначала только файлы сборки: слой с зависимостями пересобирается лишь при изменении pom.xml
COPY mvnw pom.xml lombok.config ./
COPY .mvn .mvn
RUN chmod +x mvnw
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

# Исходники и сборка jar. Тесты запускаются отдельно (mvn verify) — интеграционным
# тестам нужен Docker, которого нет внутри сборки образа.
COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -DskipTests package \
    && cp target/restaurant-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

# ---------- Этап 2: запуск ----------
FROM eclipse-temurin:21-jre AS runtime

# Часовой пояс сети ресторанов: проверка «бронь не в прошлом» использует время сервера
ENV TZ=Europe/Moscow \
    SPRING_PROFILES_ACTIVE=docker \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Dfile.encoding=UTF-8"

RUN groupadd --system app && useradd --system --gid app --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app

# Слои Spring Boot: зависимости меняются редко и кэшируются отдельно от кода приложения
COPY --from=build --chown=app:app /workspace/extracted/dependencies/ ./
COPY --from=build --chown=app:app /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=app:app /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=app:app /workspace/extracted/application/ ./

USER app
EXPOSE 8081

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://localhost:8081/actuator/health || exit 1

# Логи пишутся в stdout (профиль docker) — смотреть: docker compose logs -f app
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
