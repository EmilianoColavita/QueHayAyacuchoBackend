# syntax=docker/dockerfile:1
#
# Imagen de producción del backend de Que hay Ayacucho.
#
#   docker build -t quehay-backend .
#
# Etapas:
#   1. build:   compila con el Maven wrapper y separa el jar en capas
#               (dependencias / loader / snapshots / aplicación) para aprovechar la cache de Docker.
#   2. runtime: JRE 21 liviano (Alpine), usuario no root, perfil prod y healthcheck con actuator.
#
# Los tests NO se corren acá: necesitan Docker (Testcontainers). Los corre GitHub Actions (mvnw verify).

ARG JAVA_VERSION=21

############################
# 1. Build
############################
FROM eclipse-temurin:${JAVA_VERSION}-jdk-alpine AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

COPY src src
# El repositorio local de Maven (~/.m2) va en una cache de BuildKit: entre builds no se vuelven a
# descargar Maven ni las dependencias, y no quedan dentro de ninguna capa de la imagen.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

############################
# 2. Runtime
############################
FROM eclipse-temurin:${JAVA_VERSION}-jre-alpine AS runtime

# Usuario sin privilegios (uid/gid fijos para poder dar permisos al volumen desde el host si hace falta)
RUN addgroup -S -g 10001 quehay \
    && adduser -S -u 10001 -G quehay -h /app -s /sbin/nologin quehay \
    && mkdir -p /app/media \
    && chown -R quehay:quehay /app

WORKDIR /app

# Una capa por grupo, de la que menos cambia a la que más
COPY --from=build --chown=quehay:quehay /workspace/extracted/dependencies/ ./
COPY --from=build --chown=quehay:quehay /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=quehay:quehay /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=quehay:quehay /workspace/extracted/application/ ./

# Defaults de producción. Lo sensible (DB_*, MEDIA_PUBLIC_URL, CORS_ALLOWED_ORIGINS, JWT_SECRET, ADMIN_*) se pasa al correr.
# MEDIA_DIR apunta a /app/media: montar ahí un volumen persistente o se pierden las imágenes en cada deploy.
ENV SPRING_PROFILES_ACTIVE=prod \
    PORT=8080 \
    MEDIA_DIR=/app/media \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

USER quehay
EXPOSE 8080

# readiness = la app terminó de arrancar (Flyway incluido) y acepta tráfico.
# start-period generoso: la primera vez corre todas las migraciones.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -q -O /dev/null "http://127.0.0.1:${PORT}/actuator/health/readiness" || exit 1

# exec: java queda como PID 1 y recibe el SIGTERM de docker stop (apagado ordenado)
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher \"$@\"", "--"]
