# The generator in a container: docker run --rm -v "$PWD":/work ghcr.io/pcmnac/wsdl2plsql -i service.wsdl -n pk_service -o out
# The release workflow builds it from the jar of the same tag (see .github/workflows/release.yml).
# Base image pinned by digest; Dependabot (docker ecosystem) proposes updates.
FROM eclipse-temurin:21-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b

LABEL org.opencontainers.image.source="https://github.com/pcmnac/wsdl2plsql" \
      org.opencontainers.image.description="Generates Oracle PL/SQL clients for SOAP services from a WSDL" \
      org.opencontainers.image.licenses="MIT"

RUN useradd --system --uid 10001 --create-home wsdl2plsql
COPY --chown=10001:10001 target/wsdl2plsql.jar /app/wsdl2plsql.jar
USER 10001
WORKDIR /work
ENTRYPOINT ["java", "-jar", "/app/wsdl2plsql.jar"]
