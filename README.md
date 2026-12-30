# ms-products-tbd

Microservicio de referencia (catálogo de productos, Spring Boot 4.2, Java 17 (runtime Java 21), Maven) con **Trunk-Based Development + ramas de release**. La variante GitFlow es `ms-products-gitflow`.

## Workflows

| Archivo | Disparador | Hace | Orquestador |
|---|---|---|---|
| `workflow-pr.yml` | PR a `main` o `release/*` | Análisis: título, ramas, commits, secretos, linters de CI, Sonar, CodeQL, SCA, IaC, imagen | `workflow-backend-ms-aks-pr` |
| `workflow-dev.yml` | push a `main` (PR `feature/*` completado) | CI + imagen `vX.Y.Z-dev.N` → **dev** + smoke + regresión | `workflow-backend-ms-aks-dev` |
| `workflow-qa.yml` | push a `release/X.Y.Z` (crear la rama o cherry-pick) | CI + `vX.Y.Z-rc.N` (tag) → **qa** + regresión, k6, chaos, DAST → gates → **aprobación de QA** (environment `release`) → tag `vX.Y.Z` (misma imagen, Release pre-release) | `workflow-backend-ms-aks-qa` |
| `workflow-prod.yml` | **manual**, desde el tag `vX.Y.Z` o indicando `release-tag` | Valida la versión certificada → **prod** con aprobación → Release Latest | `workflow-backend-ms-aks-prod` |
| `workflow-rollback.yml` | manual | Vuelve dev, qa o prod a una versión ya desplegada (prod con aprobación) | `workflow-backend-ms-aks-rollback` |

```mermaid
gitGraph
  commit id: "feat A"
  commit id: "feat B" tag: "dev v1.2.0-dev.N"
  branch release/1.2.0
  commit id: "rc.1 → qa"
  checkout main
  commit id: "fix X"
  checkout release/1.2.0
  cherry-pick id: "fix X"
  commit id: "rc.2 → qa → sign-off QA → workflow-prod.yml" tag: "v1.2.0"
  checkout main
  commit id: "feat C"
```

## Cómo liberar

1. En `main`, el CHANGELOG debe tener `## [1.2.0]` como primera versión (moviendo lo de `[Unreleased]`).
2. `git switch -c release/1.2.0 && git push -u origin release/1.2.0`. `workflow-qa.yml` despliega `rc.1` en qa, corre los gates y, si pasan, espera la **aprobación de QA** (environment `release`); al aprobar crea `v1.2.0` (Release en pre-release).
3. ¿Un bug en qa antes del sign-off? Arréglalo **en main** (PR normal) y llévalo con PR `hotfix/...` → `release/1.2.0`: se genera `rc.2` y el ciclo se repite (el sign-off pendiente del rc anterior ya no se puede aprobar: solo se certifica el último rc). Después del sign-off, el arreglo sale como `1.2.1`.
4. Actions → **prod** → Run workflow → "Use workflow from: Tags → `v1.2.0`" (o `main` con `release-tag: v1.2.0`) → aprobación del environment `prod` → canary → smoke → Release Latest.
5. Tras liberar, la rama `release/1.2.0` se puede borrar; **no se fusiona de vuelta a main**.
6. Rollback: Actions → rollback → ambiente (+ versión opcional) + motivo.

## Evaluación del modelo (TBD con ramas de release)

**Lo que está bien**
- Es un patrón reconocido de TBD ("branch for release"): `main` siempre integrable y desplegado continuamente a dev, y una rama de estabilización corta por versión que congela el alcance para qa y prod.
- QA certifica un commit (tag `vX.Y.Z`) y prod compila exactamente ese tag. Con el acceso segmentado por ambiente, prod no puede traer la imagen de qa, así que la publica en su propio ACR.
- Mismo modelo que GitFlow: QA certifica la versión (tag `vX.Y.Z`) y prod la despliega en un run aparte (`workflow-prod.yml`), con aprobaciones separadas de QA y de prod.

**Riesgos y cómo quedan cubiertos**
| Riesgo | Mitigación implementada |
|---|---|
| Ramas de release que viven semanas y divergen de main | Solo admiten PRs `hotfix/*` o `fix/*` con título `fix:` (`pr-governance`); recomendación: < 1 semana |
| Fix aplicado solo en release y perdido en main | Regla "fix primero en main, luego cherry-pick"; la rama nunca se fusiona de vuelta |
| Rama `release/1.2.0` con CHANGELOG en otra versión | `version-resolve` exige que el nombre de la rama coincida con el CHANGELOG |
| Sign-off de QA pendiente durante días | El run espera hasta 30 días; un nuevo rc lo reemplaza. Recomendación: SLA de aprobación de QA |
| Versión certificada que nunca llega a prod | Queda en pre-release (Port muestra la versión real por ambiente); `rollback` solo considera versiones publicadas |

**Recomendaciones**
- Ramas `feature/*` de menos de 2 días y feature flags para lo incompleto: es lo que hace sostenible desplegar `main` en cada merge.
- Cuando el equipo tenga métricas DORA estables, evaluar liberar directamente desde `main` (sin ramas de release) y usar la rama solo para hotfixes.
- El rc se recompila en la rama de release aunque su commit sea igual al de `main`. Si quieres evitarlo, el siguiente paso es reusar la imagen `-dev.N` del mismo commit (promoción por digest) cuando no hubo cherry-picks.

## API

Contrato en `api/openapi.yaml` (el servicio publica el suyo en `/v3/api-docs`).

| Método y ruta | Hace |
|---|---|
| `GET /api/v1/products` | Lista todo, ordenado por SKU |
| `GET /api/v1/products/search` | Filtros `q`, `category`, `minPrice`, `maxPrice`, `inStock`; `page`, `size` (1-100) y `sort` (`sku`, `name`, `price`, `stock` o `updatedAt`, con `,asc` o `,desc`) |
| `GET /api/v1/products/sku/{sku}` | Busca por SKU normalizado (`sku 002` = `SKU-002`) |
| `GET /api/v1/products/low-stock` | Stock menor o igual a `products.low-stock-threshold` (5) |
| `GET /api/v1/products/summary` | Total de productos y unidades, valor del inventario, stock bajo y productos por categoría |
| `GET`, `PUT`, `PATCH`, `DELETE /api/v1/products/{id}` | CRUD; `PATCH` modifica solo los campos enviados |
| `POST /api/v1/products/{id}/stock-movements` | `{ "delta": 5 }` suma y `{ "delta": -2 }` descuenta; 409 si el stock quedaría negativo |

Errores en Problem Details (RFC 9457): 400 con `errors` por campo, 404 si no existe, y 409 por SKU repetido, stock insuficiente o modificación concurrente (`@Version`).

**Datos.** Usa Spring Data JPA sobre H2 en memoria, y Flyway crea el esquema y los 3 productos semilla. Cada pod tiene su propia base y la pierde al reiniciarse: es un servicio de referencia. Para persistir de verdad, cambia el datasource y el driver; las migraciones se mantienen.

**Caché.** Caffeine guarda el producto por id y el resumen, se invalida en cada cambio y expira a los 60 s.

**Métricas.** Además de las de Spring, publica `products_stock_movements_total{type}` y `cache_*`.

## Pruebas

- `mvn verify`: unitarias de servicio (`@DataJpaTest` con Flyway), API con MockMvc, handler de errores y reglas de arquitectura (ArchUnit). JaCoCo exige 90 % de líneas y 85 % de ramas.
- Karate (platform-testing-automation): el pipeline pasa `test-suite: ms-products,ms-products-tbd`. `ms-products` es la suite común con gitflow (CRUD y validaciones) y `ms-products-tbd` cubre búsqueda, SKU, PATCH, stock y resumen. Los `@smoke` son de solo lectura y también corren en prod.
- Colección de Postman (`collections/smoke.postman_collection.json`): después del smoke de Karate, el deploy la corre con Newman en dev, qa y prod. Solo usa GET, porque en prod no se permite otro método. La URL llega en `{{baseUrl}}`; no agregues archivos de environment.

## Pruebas E2E con mocks

`e2e/e2e.yaml` activa el nivel mínimo de `testing-automation/e2e-mocks`: en cada PR se levanta el jar y Schemathesis prueba `api/openapi.yaml` contra él, sin pruebas escritas a mano. Falla si el servicio responde 5xx, un código no documentado o una respuesta fuera de esquema.

- 409 (SKU repetido) es regla de negocio y se acepta como respuesta válida.
- `positive_data_acceptance` está desactivado: con precios de dos decimales la herramienta genera valores como `0.9400000000000001`, que el servicio rechaza con razón (`@Digits(fraction = 2)`).

```bash
node ../platform-actions/testing-automation/e2e-mocks/dist/index.mjs --stack java
```

## Local

```bash
mvn verify
java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination target/extracted
docker build -t ms-products:local .     # el Dockerfile solo copia target/extracted (no compila)
```
