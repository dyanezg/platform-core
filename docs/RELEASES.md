# Guía de Releases Automáticas (Release Please)

Tanto `platform-core` como los microservicios basados en el workflow reutilizable (`sample-service`) gestionan el versionado **SemVer**, el `CHANGELOG.md`, los tags y las GitHub Releases de forma automática con **[Release Please](https://github.com/googleapis/release-please)** y **Conventional Commits**.

No hay que editar versiones en los `pom.xml` a mano.

---

## 1. Conventional Commits y cálculo de versión

Release Please analiza los mensajes de commit que llegan a `main` y decide el salto de versión automáticamente.

| Prefijo del commit | Ejemplo | Efecto en SemVer (`0.x.y`, pre-1.0) | Efecto en SemVer (`>= 1.0.0`) | ¿Abre/actualiza Release PR? |
| --- | --- | --- | --- | --- |
| `fix:` | `fix: evitar NPE al leer flag vacío` | **Patch** (`0.1.0` → `0.1.1`) | **Patch** (`1.0.0` → `1.0.1`) | Sí |
| `feat:` | `feat: añadir filtro de auditoría` | **Minor** (`0.1.0` → `0.2.0`) | **Minor** (`1.0.0` → `1.1.0`) | Sí |
| `feat!:` / `BREAKING CHANGE:` | `feat!: cambiar contrato de items` | **Minor** (`0.1.0` → `0.2.0`) | **Major** (`1.0.0` → `2.0.0`) | Sí |
| `docs:`, `ci:`, `chore:`, `test:`, `refactor:`, `style:` | `docs: actualizar diagrama` | Sin cambio | Sin cambio | No |

> Mientras la versión sea `0.x.y`, `bump-minor-pre-major: true` evita saltar a `1.0.0` automáticamente. Para publicar `1.0.0` cuando el proyecto esté listo, añade una línea `Release-As: 1.0.0` en el cuerpo de un commit (footer).

---

## 2. Cambios solo de documentación

Para evitar compilaciones, publicaciones o despliegues innecesarios cuando solo se toca documentación:

- Los workflows incluyen `paths-ignore: ['docs/**', '**/*.md']`, por lo que un cambio exclusivo en `docs/` o en cualquier `.md` **no dispara** el pipeline.
- `release-please-config.json` incluye `"exclude-paths": ["docs", ".github", "README.md"]`, de modo que los commits que solo afectan a esos ficheros nunca disparan una release.

---

## 3. Flujo en `platform-core` (GitHub Packages)

Workflow: `.github/workflows/publish-platform.yml`

```text
PR a main ──► verify (mvn clean verify)
                 │
Merge a main ────┼──► verify ──► release-please
                                      │
          ┌───────────────────────────┴───────────────────────────┐
          │ Commit normal (feat:/fix:)                            │ Merge de la Release PR
          ▼                                                       ▼
  Crea o actualiza la PR                                  Crea tag vX.Y.Z + GitHub Release
  "chore(main): release X.Y.Z"                            y ejecuta publish:
  (actualiza pom.xml + CHANGELOG.md)                      mvn deploy ──► GitHub Packages
```

1. Trabaja en una rama y abre una PR hacia `main` usando Conventional Commits (`feat:`, `fix:`, etc.). El job `verify` valida la compilación y tests.
2. Al mergear a `main`, `release-please` crea (o actualiza si ya existe) una **Release PR** (`chore(main): release X.Y.Z`) con:
   - El bump automático en `pom.xml`, `platform-parent/pom.xml`, `platform-starter/pom.xml` y `.release-please-manifest.json`.
   - El `CHANGELOG.md` actualizado.
   - En este paso **no** se publica nada en GitHub Packages (así evitas errores `409 Conflict` por versión duplicada).
3. Puedes acumular varios `feat:`/`fix:` en `main`: Release Please irá actualizando la misma Release PR.
4. Cuando quieras liberar la versión, **mergea la Release PR**. Eso crea el tag `vX.Y.Z`, la GitHub Release y ejecuta automáticamente `mvn deploy` a GitHub Packages (`https://maven.pkg.github.com/dyanezg/platform-core`).

> Si necesitas reintentar manualmente una publicación (por ejemplo tras un fallo transitorio de red), puedes lanzar `publish-platform.yml` con `workflow_dispatch`.

---

## 4. Flujo en microservicios (`sample-service`, Cloud Run DEV y PRO)

Workflow reutilizable: `dyanezg/platform-core/.github/workflows/reusable-service-ci-cd.yml@main`

```text
PR a main ──► verify (mvn clean verify)
                 │
Merge a main ────┼──► verify ──► release-please ──► build-and-push ──► deploy-dev (auto)
                                      │                                      │
          ┌───────────────────────────┴──────────────────────────┐           │
          │ Commit normal (feat:/fix:)                           │           │
          ▼                                                      │           │
  Actualiza Release PR                                           │           │
  Imagen :git-sha desplegada en DEV                              │           │
  (deploy-pro se omite)                                          │           │
                                                                 │           │
          │ Merge de la Release PR ("chore(main): release X.Y.Z")│           │
          ▼                                                      ▼           ▼
  Crea tag vX.Y.Z + GitHub Release                      Imagen :X.Y.Z (+ :git-sha)
  y habilita deploy-pro ────────────────────────────────────────────────► deploy-pro
                                                                          (aprobación manual)
```

| Evento | `verify` | `release-please` | Imagen en Artifact Registry | `deploy-dev` | `deploy-pro` |
| --- | :---: | :---: | --- | :---: | :---: |
| Pull Request a `main` | Sí | No | No | No | No |
| Push a `main` (commit normal) | Sí | Crea/actualiza Release PR | `:<sha>` | **Auto** | Omitido |
| Push a `main` (merge de Release PR) | Sí | Crea tag `vX.Y.Z` + Release | `:X.Y.Z` y `:<sha>` | **Auto** (`:X.Y.Z`) | **Aprobación manual** (`:X.Y.Z`) |
| `workflow_dispatch` (manual) | Sí | Omitido | `:<sha>` | **Auto** | **Aprobación manual** |

De este modo:
- **DEV** siempre tiene la última versión de `main` de forma continua.
- **PRO** solo se despliega cuando cierras una Release PR (y tras tu aprobación manual en el entorno `pro`), usando exactamente la misma imagen inmutable `:X.Y.Z` ya verificada en DEV.
- En caso de emergencia, puedes lanzar el workflow manualmente (`workflow_dispatch`) para desplegar sin pasar por una Release PR (manteniendo la aprobación manual en `pro`).

---

## 5. Archivos de configuración y permisos en GitHub

### Archivos en cada repositorio

- `release-please-config.json`: define `release-type: "maven"`, `skip-snapshot: true` (evita PRs extra con `-SNAPSHOT`), `bump-minor-pre-major: true` y los módulos/rutas excluidas.
- `.release-please-manifest.json`: registra la última versión publicada por Release Please. **No lo edites manualmente** salvo para cambiar el punto de partida inicial.

> En los microservicios (`sample-service`), Release Please actualiza únicamente el `<version>` propio del microservicio en `pom.xml`, dejando intacto `<parent><version>` (`platform-parent`).

### Permiso obligatorio en GitHub (una vez por repositorio)

En **cada** repositorio (`platform-core` y `sample-service`), ve a:

**Settings → Actions → General → Workflow permissions**

y activa:

- **Read and write permissions** (o permisos granulares en el workflow, ya configurados)
- **Allow GitHub Actions to create and approve pull requests** ✅

Sin esa casilla, el job `release-please` fallará con `GitHub Actions is not permitted to create or approve pull requests`.

---

## 6. Buenas prácticas

- **No hagas push directo de código a `main`**: abre siempre una rama y PR para que `verify` valide antes de entrar en `main` (opcionalmente activa Branch Protection en `main` exigiendo el check `verify`).
- **Usa títulos de PR con Conventional Commits** si haces *Squash and merge*, ya que ese título será el mensaje de commit en `main` que leerá Release Please.
- **Forzar una versión concreta** (ej. paso a `1.0.0`): añade un commit con footer:
  ```text
  chore: preparar primera versión estable

  Release-As: 1.0.0
  ```
