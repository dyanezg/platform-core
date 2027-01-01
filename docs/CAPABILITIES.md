# Capacidades y Alcance de `platform-core`

## 1. Alcance actual

En su versión actual (`0.1.x`), `platform-core` provee **únicamente una capa base para microservicios HTTP/REST** junto con capacidades transversales de plataforma (seguridad, configuración dinámica, observabilidad, auditoría de tráfico y CI/CD).

No impone ni empaqueta drivers de bases de datos, clientes HTTP/gRPC salientes ni brokers de mensajería. Esas integraciones se deciden por microservicio y solo se promueven al core como starters opcionales cuando exista una necesidad real y repetida.

---

## 2. Capacidades incluidas hoy en `platform-core`

| Área | Capacidad incluida hoy | Clases / mecanismo |
|---|---|---|
| **Base técnica y BOM** | Java 25, Spring Boot `3.5.16`, UTF-8, versiones alineadas de OpenTelemetry (`2.34.0`) y Flagsmith (`8.6.0`), configuración de GitHub Packages | `platform-parent/pom.xml` |
| **Web REST y validación** | Servidor HTTP Spring MVC, Bean Validation (`spring-boot-starter-validation`) y Actuator (`/actuator/health`, probes `liveness`/`readiness`) | `platform-starter/pom.xml` |
| **Errores estándar** | Respuestas de error RFC 7807 (`ProblemDetail`) enriquecidas con `traceId` de OpenTelemetry | `PlatformWebAutoConfiguration`, `PlatformExceptionHandler` |
| **Seguridad OIDC / JWT** | OAuth2 Resource Server stateless (Auth0) con validación de firma RS256, `issuer` y claim `aud`, `@EnableMethodSecurity`, y fallback abierto en local si no hay `issuer-uri` | `PlatformSecurityAutoConfiguration`, `PlatformSecurityProperties`, `AudienceValidator`, `IssuerUriPresentCondition` |
| **Configuración dinámica** | Interfaz `DynamicConfigService` respaldada por Flagsmith (caché TTL sin hilos en background, compatible con scale-to-zero) + fallback local seguro | `PlatformDynamicConfigAutoConfiguration`, `PlatformConfigProperties`, `FlagsmithDynamicConfigService`, `FallbackDynamicConfigService` |
| **Observabilidad (OTel)** | Auto-configuración de OpenTelemetry OTLP (`http/protobuf`) para trazas, métricas y logs hacia Grafana Cloud + etiqueta `deployment.environment` | `PlatformEnvironmentPostProcessor`, `opentelemetry-spring-boot-starter` |
| **Auditoría de tráfico HTTP** | Filtro HTTP on-demand que emite eventos estructurados `TRAFFIC_AUDIT` cuando se activa por propiedad, cabecera `X-Traffic-Audit: true`, OTel Baggage (`traffic.audit=true`) o flag `traffic_audit_enabled` | `PlatformTrafficAuditAutoConfiguration`, `PlatformTrafficAuditProperties`, `TrafficAuditFilter`, `TrafficAuditRecord` |
| **CI/CD y Releases** | Pipeline reutilizable trunk-based (`verify` → `release-please` → `build-and-push` → `deploy-dev` → `deploy-pro` con aprobación manual) y publicación Maven de la librería | `.github/workflows/reusable-service-ci-cd.yml`, `.github/workflows/publish-platform.yml` |

---

## 3. Qué se delega hoy a cada microservicio

Todo lo que no aparece en la tabla anterior queda bajo responsabilidad de cada microservicio (y, dentro de una arquitectura hexagonal, aislado en sus módulos adaptadores):

| Capacidad | Estado actual | Dónde vive hoy |
|---|---|---|
| **Arquitectura interna y dominio** | Delegado al servicio | Cada microservicio define su estructura (p. ej. 5 módulos hexagonales `domain`, `application`, `api-rest`, `infrastructure`, `boot` como en `sample-service`), manteniendo `domain` y `application` libres de frameworks |
| **Contratos API-First** | Delegado al servicio | Especificaciones OpenAPI 3.0.x / AsyncAPI / Protobuf, generación de interfaces/DTOs y reglas de compatibilidad (previsto como evolución en Fase 2) |
| **Clientes HTTP/REST salientes** | Delegado al servicio | `RestClient`, `WebClient` o Feign en el adaptador outbound correspondiente (timeouts, retries, circuit breaker, propagación OTel) |
| **gRPC (servidor y cliente)** | No incluido en core | Dependencias y stubs Protobuf propios del microservicio si lo necesita |
| **Mensajería y eventos asíncronos** | No incluido en core | Integración con Kafka, RabbitMQ, ActiveMQ/JMS, Pub/Sub o SQS, junto con idempotencia, outbox y DLQ, en módulos adaptadores del microservicio |
| **Persistencia y caché** | No incluido en core | PostgreSQL/JPA, MongoDB, Couchbase, Redis u otros almacenes elegidos por cada microservicio según su dominio |

---

## 4. Criterio de evolución: starters opcionales bajo demanda

Para evitar convertir `platform-core` en un monolito de dependencias innecesarias, cualquier nueva capacidad se rige por tres reglas:

1. **Mantener `platform-starter` fino**: solo contiene lo que prácticamente todo servicio REST necesita (observabilidad, seguridad, errores RFC 7807, configuración dinámica y auditoría).
2. **Promover solo por demanda real**: no crear wrappers preventivos; una integración entra en `platform-core` cuando varios microservicios repiten la misma configuración transversal (propagación de `traceId`/baggage, enmascarado de logs, convención de errores, health checks, métricas estándar).
3. **Empaquetar por capacidad en starters opcionales**: las futuras extensiones serán módulos independientes gestionados en el BOM de `platform-parent` para que cada adaptador importe solo lo que usa:
   - `platform-starter-rest-client` (cliente HTTP estándar con propagación OTel, timeouts, resiliencia y auditoría saliente)
   - `platform-starter-messaging-kafka` / `platform-starter-messaging-jms` (productor/consumidor con correlación OTel, convención de sobres, reintentos y DLQ)
   - `platform-starter-grpc` (interceptores de trazas, JWT y mapeo de errores)
   - `platform-starter-data-*` (solo convenciones transversales de métricas/health/observabilidad, sin ocultar el motor de persistencia)
