# syntax=docker/dockerfile:1
FROM gcr.io/distroless/java17-debian12:nonroot@sha256:06484c2a9dcc9070aeafbc0fe752cb9f73bc0cea5c311f6a516e9010061998ad

WORKDIR /app

COPY --chown=65532:65532 target/extracted/dependencies/ ./
COPY --chown=65532:65532 target/extracted/spring-boot-loader/ ./
COPY --chown=65532:65532 target/extracted/snapshot-dependencies/ ./
COPY --chown=65532:65532 target/extracted/application/ ./

USER 65532:65532
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.io.tmpdir=/tmp"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
