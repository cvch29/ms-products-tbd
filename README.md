# ms-products-tbd

Microservicio de referencia (catálogo de productos, Spring Boot 3.5, Java 17, Maven) con **Trunk-Based Development + ramas de release**. La variante GitFlow es `ms-products-gitflow`.

## Workflows

| Archivo | Disparador | Hace | Orquestador |
|---|---|---|---|
| `pr.yml` | PR a `main` o `release/*` | Análisis: título, ramas, commits, secretos, linters de CI, Sonar, CodeQL, SCA, IaC, imagen | `workflow-backend-ms-aks-pr` |
| `dev.yml` | push a `main` (PR `feature/*` completado) | CI + imagen `vX.Y.Z-dev.N` → **dev** + smoke + regresión | `workflow-backend-ms-aks-dev` |
| `release.yml` | push a `release/X.Y.Z` (crear la rama o cherry-pick) | CI + `vX.Y.Z-rc.N` (tag) → **qa** + regresión, k6, chaos, DAST → tag `vX.Y.Z` (misma imagen) → **prod** con aprobación | `workflow-backend-ms-aks-release` (+ `workflow-backend-ms-aks-prod`) |
| `rollback.yml` | manual | Vuelve dev, qa o prod a una versión ya desplegada (prod con aprobación) | `workflow-backend-ms-aks-rollback` |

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
  commit id: "rc.2 → qa → v1.2.0 → prod" tag: "v1.2.0"
  checkout main
  commit id: "feat C"
```

## Cómo liberar

1. En `main`, el CHANGELOG debe tener `## [1.2.0]` como primera versión (moviendo lo de `[Unreleased]`).
2. `git switch -c release/1.2.0 && git push -u origin release/1.2.0`. `release.yml` despliega `rc.1` en qa, corre los gates y, si pasan, crea `v1.2.0` y espera la aprobación del environment `prod`.
3. ¿Un bug en qa? Arréglalo **en main** (PR normal) y llévalo con PR `cherry-pick/...` → `release/1.2.0`: se genera `rc.2` y el ciclo se repite. El run anterior en espera de aprobación queda reemplazado.
4. Tras liberar, la rama `release/1.2.0` se puede borrar; **no se fusiona de vuelta a main**.
5. Rollback: Actions → rollback → ambiente (+ versión opcional) + motivo.

## Evaluación del modelo (TBD con ramas de release)

**Lo que está bien**
- Es un patrón reconocido de TBD ("branch for release"): `main` siempre integrable y desplegado continuamente a dev, y una rama de estabilización corta por versión que congela el alcance para qa y prod.
- Construir una vez por rc y promover el mismo digest de qa a prod elimina el "funciona en qa pero no en prod".
- Que qa → tag → prod viva en un solo run da trazabilidad completa (un run = un release), y la aprobación en prod mantiene el control humano.

**Riesgos y cómo quedan cubiertos**
| Riesgo | Mitigación implementada |
|---|---|
| Ramas de release que viven semanas y divergen de main | Solo admiten PRs `cherry-pick/*` o `fix/*` con título `fix:` (`pr-governance`); recomendación: < 1 semana |
| Fix aplicado solo en release y perdido en main | Regla "fix primero en main, luego cherry-pick"; la rama nunca se fusiona de vuelta |
| Rama `release/1.2.0` con CHANGELOG en otra versión | `version-resolve` exige que el nombre de la rama coincida con el CHANGELOG |
| Aprobación de prod pendiente durante días | El run espera hasta 30 días; un nuevo rc lo reemplaza. Recomendación: SLA de aprobación y `wait timer` en el environment |
| Tag final creado aunque prod no se apruebe | Opcional: agregar reviewers al environment `release` para aprobar antes del tag |

**Recomendaciones**
- Ramas `feature/*` de menos de 2 días y feature flags para lo incompleto: es lo que hace sostenible desplegar `main` en cada merge.
- Cuando el equipo tenga métricas DORA estables, evaluar liberar directamente desde `main` (sin ramas de release) y usar la rama solo para hotfixes.
- El rc se recompila en la rama de release aunque su commit sea igual al de `main`. Si quieres evitarlo, el siguiente paso es reusar la imagen `-dev.N` del mismo commit (promoción por digest) cuando no hubo cherry-picks.

## Local

```bash
mvn verify
java -Djarmode=tools -jar target/app.jar extract --layers --launcher --destination target/extracted
docker build -t ms-products:local .     # el Dockerfile solo copia target/extracted (no compila)
```
