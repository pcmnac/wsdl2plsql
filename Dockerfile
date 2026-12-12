# The generator in a container: docker run --rm -v "$PWD":/work ghcr.io/pcmnac/wsdl2plsql -i service.wsdl -n pk_service -o out
# The release workflow builds it from the jar of the same tag (see .github/workflows/release.yml).
# Base image pinned by digest; Dependabot (docker ecosystem) proposes updates.
FROM eclipse-temurin:24-jre@sha256:8cb2387a28af84cf0db0948d9c67d4480192f4e567027a3963f145d218e8b4f2

LABEL org.opencontainers.image.source="https://github.com/pcmnac/wsdl2plsql" \
      org.opencontainers.image.description="Generates Oracle PL/SQL clients for SOAP services from a WSDL" \
      org.opencontainers.image.licenses="MIT"

RUN useradd --system --uid 10001 --create-home wsdl2plsql
COPY --chown=10001:10001 target/wsdl2plsql.jar /app/wsdl2plsql.jar
USER 10001
WORKDIR /work
ENTRYPOINT ["java", "-jar", "/app/wsdl2plsql.jar"]
