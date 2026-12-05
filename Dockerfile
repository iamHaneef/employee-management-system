# Runtime image only: the JAR is built beforehand by Maven (mvn clean package),
# which is exactly what the Jenkins pipeline does before this image is built.
# The fully-qualified name works in both Podman and Docker.
FROM docker.io/library/eclipse-temurin:17-jre

WORKDIR /app

# Run as an unprivileged user instead of root.
RUN useradd --system --no-create-home emsuser
USER emsuser

COPY target/ems.jar /app/ems.jar

# No EXPOSE: this is a console application, it listens on no port.
# No credentials here. Pass them at run time:
#   -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=...
# The program is interactive, so run it with -it.
ENTRYPOINT ["java", "-jar", "/app/ems.jar"]
