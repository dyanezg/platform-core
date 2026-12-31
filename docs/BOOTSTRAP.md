# Guía de Bootstrap del Piloto (Cero Infraestructura)

Guía reproducible para configurar las 5 cuentas *free-tier*, los 2 repositorios en GitHub y el acceso OIDC sin claves estáticas.

## 1. GitHub: repositorios y entornos

1. Crea los repositorios públicos `platform-core` y `sample-service`.
2. En **ambos** repositorios (`platform-core` y `sample-service`) → **Settings → Actions → General → Workflow permissions**, activa **Allow GitHub Actions to create and approve pull requests** (necesario para que Release Please abra las Release PRs).
3. En `sample-service` → **Settings → Environments**:
   - **`dev`**: sin reglas de protección (auto-deploy en cada push de código a `main`).
   - **`pro`**: activa **Required reviewers** con tu usuario de GitHub (se ejecuta al mergear una Release PR o en `workflow_dispatch`, siempre con promoción manual).

## 2. Google Cloud: Cloud Run + Artifact Registry + Workload Identity Federation

Ejecuta en **Google Cloud Shell** (recomendable crear antes una alerta de presupuesto de 1 €):

```bash
export GCP_PROJECT_ID="<tu-gcp-project-id>"
export GITHUB_OWNER="<tu-usuario-github>"
export GCP_REGION="europe-west1"
export GITHUB_REPO="sample-service"
export AR_REPO="platform-pilot"
export SA_NAME="github-deployer"
export POOL_NAME="github-pool"
export PROVIDER_NAME="github-provider"

gcloud config set project "$GCP_PROJECT_ID"
gcloud services enable run.googleapis.com artifactregistry.googleapis.com iamcredentials.googleapis.com iam.googleapis.com

gcloud artifacts repositories create "$AR_REPO" \
  --repository-format=docker \
  --location="$GCP_REGION" \
  --description="Platform Pilot container images"

cat <<'EOF' > /tmp/ar-cleanup-policy.json
[
  { "name": "delete-old", "action": { "type": "Delete" }, "condition": { "olderThan": "1d" } },
  { "name": "keep-latest-3", "action": { "type": "Keep" }, "mostRecentVersions": { "keepCount": 3 } }
]
EOF

gcloud artifacts repositories set-cleanup-policies "$AR_REPO" \
  --location="$GCP_REGION" \
  --policy=/tmp/ar-cleanup-policy.json

gcloud iam service-accounts create "$SA_NAME" --display-name="GitHub Actions Cloud Run Deployer"
export SA_EMAIL="${SA_NAME}@${GCP_PROJECT_ID}.iam.gserviceaccount.com"

for ROLE in roles/run.admin roles/artifactregistry.writer roles/iam.serviceAccountUser; do
  gcloud projects add-iam-policy-binding "$GCP_PROJECT_ID" --member="serviceAccount:${SA_EMAIL}" --role="$ROLE"
done

export PROJECT_NUMBER=$(gcloud projects describe "$GCP_PROJECT_ID" --format="value(projectNumber)")
gcloud iam workload-identity-pools create "$POOL_NAME" --location="global" --display-name="GitHub Actions Pool"
gcloud iam workload-identity-pools providers create-oidc "$PROVIDER_NAME" \
  --location="global" \
  --workload-identity-pool="$POOL_NAME" \
  --display-name="GitHub OIDC Provider" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.actor=assertion.actor,attribute.repository=assertion.repository,attribute.repository_owner=assertion.repository_owner" \
  --attribute-condition="assertion.repository_owner == '${GITHUB_OWNER}'"

gcloud iam service-accounts add-iam-policy-binding "$SA_EMAIL" \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/${POOL_NAME}/attribute.repository/${GITHUB_OWNER}/${GITHUB_REPO}"
```

## 3. Grafana Cloud Free (OTLP)

En Grafana Cloud Portal → **OpenTelemetry → Configure → Generate now**:
- `OTEL_EXPORTER_OTLP_ENDPOINT` (Variable en `sample-service`)
- `OTEL_EXPORTER_OTLP_HEADERS` (Secret en `sample-service`, formato `Authorization=Basic <base64>`)

## 4. Auth0 Free (OIDC / JWT RS256)

1. **Applications → APIs → Create API**: Identifier `https://api.platform-pilot.dev`, algoritmo `RS256`, permisos `read:items` y `write:items`.
2. **Applications → Create Application** (Machine to Machine): autorizar sobre la API con ambos permisos.
3. Guardar como Variables en `sample-service`: `AUTH0_ISSUER_URI` (con `/` final) y `AUTH0_AUDIENCE`.

## 5. Flagsmith Cloud Free (configuración dinámica)

1. Crea el proyecto `sample-service` (entornos `Development` y `Production`).
2. Crea una **Server-side Environment Key** (`ser.*`) en cada entorno desde **`<> SDK Keys`**.
3. Crea las features `traffic_audit_enabled` (`true` en DEV, `false` en PRO) y `greeting_message` (`"Hola desde DEV (ConfigNow)"` / `"Hola desde PRO (ConfigNow)"`).
4. Guarda cada key como Environment Secret `FLAGSMITH_API_KEY` en `dev` y `pro`.

## 6. Checklist de configuración en `sample-service`

- **Repository Secrets (6)**: `GCP_PROJECT_ID`, `GCP_REGION`, `GCP_AR_REPO`, `GCP_SERVICE_ACCOUNT`, `GCP_WIF_PROVIDER`, `OTEL_EXPORTER_OTLP_HEADERS`
- **Repository Variables (3)**: `OTEL_EXPORTER_OTLP_ENDPOINT`, `AUTH0_ISSUER_URI`, `AUTH0_AUDIENCE`
- **Environment Secrets (`dev` y `pro`)**: `FLAGSMITH_API_KEY`
