# syntax=docker/dockerfile:1
FROM gcr.io/distroless/java21-debian13:nonroot@sha256:249e69f52732caa6fe4d316fbad209a624ca9652f9c3f61a0dfc91105bdee0e3

WORKDIR /app

COPY --chown=65532:65532 target/extracted/dependencies/ ./
COPY --chown=65532:65532 target/extracted/spring-boot-loader/ ./
COPY --chown=65532:65532 target/extracted/snapshot-dependencies/ ./
COPY --chown=65532:65532 target/extracted/application/ ./

USER 65532:65532
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.io.tmpdir=/tmp"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
