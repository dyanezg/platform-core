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
  - `publish-platform.yml`: valida PRs/pushes, gestiona releases SemVer con Release Please y publica `platform-parent` y `platform-starter` en GitHub Packages al mergear la Release PR.
  - `reusable-service-ci-cd.yml`: pipeline completo Verify → Release Please → Artifact Registry (OIDC/WIF) → Cloud Run `dev` (continuo en `main`) → Cloud Run `pro` (en Release PR con aprobación manual).

## Documentación

- [Capacidades y alcance actual (`platform-core` vs microservicios)](docs/CAPABILITIES.md)
- [Arquitectura y configuración](docs/ARCHITECTURE.md)
- [Guía de bootstrap de cuentas y secretos](docs/BOOTSTRAP.md)
- [Guía de releases automáticas (Release Please)](docs/RELEASES.md)

## Compilación local

```bash
mvn clean install
```

## Releases y publicación en GitHub Packages

Las versiones se gestionan automáticamente con **Release Please** y **Conventional Commits** (`fix:`, `feat:`, `feat!:`).

- Cada push con cambios de código a `main` ejecuta `verify` y actualiza una **Release PR** (`chore(main): release X.Y.Z`) sin publicar todavía.
- Al **mergear la Release PR**, se crea el tag `vX.Y.Z`, la GitHub Release y se publica automáticamente en `https://maven.pkg.github.com/dyanezg/platform-core`.
- Los cambios exclusivos en `docs/**` o `*.md` no disparan el workflow.

Consulta todos los detalles del flujo (tanto para `platform-core` como para microservicios) en [docs/RELEASES.md](docs/RELEASES.md).
