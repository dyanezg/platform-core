# Arquitectura y Configuración del Piloto Zero-Infra (`platform-pilot`)

## 1. Vista de alto nivel

```mermaid
flowchart LR
    DEV["Desarrollador / QA"]

    subgraph PLAT["1. Plataforma (GitHub)"]
        CORE["platform-core<br/>Starter Java + Workflows"]
        SVC["sample-service<br/>Código + Secrets/Vars"]
        CORE -.->|librería + CI/CD| SVC
    end

    subgraph RUN["2. Runtime (GCP · europe-west1)"]
        CR["Cloud Run<br/>sample-service (dev / pro)<br/>scale-to-zero"]
    end

    subgraph SAAS["3. Servicios externos (Free Tier)"]
        AUTH0["Auth0<br/>Seguridad OAuth2 / JWT"]
        FS["Flagsmith<br/>Config dinámica (dev/pro)"]
        GC["Grafana Cloud<br/>Métricas · Logs · Trazas"]
    end

    SVC -->|Deploy OIDC<br/>dev auto · pro manual| CR
    DEV -->|Bearer JWT| CR
    DEV -.->|1. Obtiene token| AUTH0

    CR -.->|Valida JWT| AUTH0
    CR -->|Lee flags| FS
    CR -->|Envía OTLP| GC
```

## 2. Flujo de entrega (CI/CD — "mini-AdminConfig")

```mermaid
flowchart LR
    PUSH["Push a main<br/>(sample-service)"] --> BUILD["Build Maven + Docker<br/>(usa platform-starter)"]
    BUILD --> AR[("GCP Artifact Registry<br/>(auth WIF sin keys)")]
    AR --> DEV_DEPLOY["Deploy Cloud Run DEV<br/>(automático · key Flagsmith DEV)"]
    DEV_DEPLOY --> GATE{"Aprobación manual<br/>(dyanezg)"}
    GATE --> PRO_DEPLOY["Deploy Cloud Run PRO<br/>(key Flagsmith PRO)"]
```

## 3. Mapa de inyección de configuración (GitHub → Cloud Run → `platform-starter`)

| Origen en GitHub (`sample-service`) | Tipo | Variable en Cloud Run | Qué configura en `platform-starter` |
|---|---|---|---|
| `GCP_PROJECT_ID`, `GCP_REGION`, `GCP_AR_REPO`, `GCP_SERVICE_ACCOUNT`, `GCP_WIF_PROVIDER` | Repo Secrets | *(solo CI/CD)* | Login WIF, build/push a Artifact Registry y deploy a Cloud Run |
| `AUTH0_ISSUER_URI` | Repo Variable | `AUTH0_ISSUER_URI` | `platform.security.issuer-uri` (valida firma RS256 vía JWKS) |
| `AUTH0_AUDIENCE` | Repo Variable | `AUTH0_AUDIENCE` | Validador de claim `aud` (`https://api.platform-pilot.dev`) |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | Repo Variable | `OTEL_EXPORTER_OTLP_ENDPOINT` | Endpoint OTLP de Grafana Cloud |
| `OTEL_EXPORTER_OTLP_HEADERS` | Repo Secret | `OTEL_EXPORTER_OTLP_HEADERS` | Cabecera `Authorization=Basic ...` para ingesta OTLP |
| *(fijo en starter/workflow)* | Constante | `OTEL_EXPORTER_OTLP_PROTOCOL` | `http/protobuf` |
| `FLAGSMITH_API_KEY` (`dev` / `pro`) | Env Secret | `FLAGSMITH_API_KEY` | Cliente Flagsmith Server-side (`ser.*`) para config dinámica |
| *(automático por entorno)* | Workflow | `APP_ENV` (`dev`/`pro`) | Etiqueta `deployment.environment` en métricas, logs y trazas |

## 4. Evolución futura (Fase 2)

- **API-First**: contrato OpenAPI 3.0.x + generación de interfaces/DTOs + linting con Spectral + control de breaking changes con `oasdiff`.
- **API Gateway**: exposición unificada de microservicios detrás de GCP API Gateway.
