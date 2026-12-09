# syntax=docker/dockerfile:1
# Imagen SOLO de runtime. NO compila: el pipeline construye y prueba el jar en el runner
# (platform-workflows/quality-code.yml), lo separa en capas (platform-actions/shared/java-app-dist)
# y el workflow de imagen descarga ese artifact en target/extracted/ antes del docker build.
# Así la imagen contiene exactamente el binario que pasó pruebas, Sonar y SCA.
#
# Local:  mvn -B package && java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination target/extracted
#         docker build -t ms-products:local .
#
# Base distroless desde registro aprobado (mirror en ACR) y fijada por digest vía Renovate (docker:pinDigests).
FROM gcr.io/distroless/java17-debian12:nonroot@sha256:06484c2a9dcc9070aeafbc0fe752cb9f73bc0cea5c311f6a516e9010061998ad

WORKDIR /app

# Capas de menor a mayor frecuencia de cambio (mejor caché y pulls más rápidos)
COPY --chown=65532:65532 target/extracted/dependencies/ ./
COPY --chown=65532:65532 target/extracted/spring-boot-loader/ ./
COPY --chown=65532:65532 target/extracted/snapshot-dependencies/ ./
COPY --chown=65532:65532 target/extracted/application/ ./

USER 65532:65532
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.io.tmpdir=/tmp"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
