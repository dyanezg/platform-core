# platform-core

Núcleo reutilizable de la plataforma Java open-source y cero-infraestructura:

- **`platform-parent`**: Parent POM con Java 25, Spring Boot 3.5.x, OpenTelemetry Spring Boot Starter y dependencias gestionadas.
- **`platform-starter`**: Spring Boot Starter auto-configurable que aporta de serie a cualquier microservicio:
  - **Observabilidad OTLP** (`PlatformEnvironmentPostProcessor`): métricas, logs y trazas por `http/protobuf` hacia Grafana Cloud, health probes de Kubernetes/Cloud Run y etiquetado automático `deployment.environment`.
  - **Seguridad OAuth2 / OIDC** (`PlatformSecurityAutoConfiguration`): Resource Server stateless con validación RS256 + claim `aud` (Auth0) y `@EnableMethodSecurity`.
  - **Configuración dinámica** (`PlatformDynamicConfigAutoConfiguration`): abstracción `DynamicConfigService` respaldada por Flagsmith (caché TTL sin hilos en background para scale-to-zero) con fallback local seguro.
  - **Traffic Auditor** (`PlatformTrafficAuditAutoConfiguration`): auditoría HTTP on-demand activada por cabecera `X-Traffic-Audit: true`, propagación por OTel Baggage (`traffic.audit=true`) o flag dinámico `traffic_audit_enabled`, con enmascarado de cabeceras sensibles y truncado de payloads.
  - **Errores estándar RFC 7807** (`PlatformWebAutoConfiguration`): `ProblemDetail` enriquecido con `traceId` de OpenTelemetry.
- **Workflows reutilizables** (`.github/workflows/`):
  - `publish-platform.yml`: publica `platform-parent` y `platform-starter` en GitHub Packages.
  - `reusable-service-ci-cd.yml`: pipeline completo Build → Artifact Registry (OIDC/WIF) → Cloud Run `dev` (auto) → Cloud Run `pro` (aprobación manual).

## Documentación

- [Arquitectura y configuración](docs/ARCHITECTURE.md)
- [Guía de bootstrap de cuentas y secretos](docs/BOOTSTRAP.md)

## Compilación local

```bash
mvn clean install
```

## Publicación en GitHub Packages

Cada push a `main` (o ejecución manual vía `workflow_dispatch`) ejecuta `publish-platform.yml` y publica los artefactos en `https://maven.pkg.github.com/dyanezg/platform-core`.
