# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).
El pipeline toma la versión del **primer encabezado versionado** de este archivo.

## [Unreleased]

### Added
- `slug` en la respuesta de producto, generado con `Slugs.slugify` de `lib-commons` 0.2.0.
- `category` opcional en el producto (se normaliza como slug; sin valor queda `general`).
- `GET /api/v1/products/search`: búsqueda por texto, categoría, rango de precio y disponibilidad, con paginación y orden.
- `GET /api/v1/products/sku/{sku}`, `GET /api/v1/products/low-stock` y `GET /api/v1/products/summary`.
- `PATCH /api/v1/products/{id}` (modificación parcial) y `POST /api/v1/products/{id}/stock-movements` (entradas y salidas; 409 si el stock quedaría negativo).
- Persistencia con Spring Data JPA sobre H2 en memoria y esquema versionado con Flyway (`db/migration`).
- Caché Caffeine para el producto por id y el resumen del catálogo, con métricas `cache_*` en Prometheus.
- Métrica `products_stock_movements_total` por tipo (`in` | `out`).
- Pruebas de arquitectura con ArchUnit; cobertura mínima de 90 % en líneas y 85 % en ramas.

### Changed
- El SKU se normaliza con `Skus.normalize` de `lib-commons` antes de guardarlo y de validar duplicados.
- Las pruebas Karate del pipeline usan las suites `ms-products` (común con gitflow) y `ms-products-tbd`.

### Fixed
- Un SKU que pasa el patrón pero no se puede normalizar (por ejemplo `---`) respondía 500; ahora responde 400.
- Un JSON mal formado responde 400 con Problem Details.

## [1.2.4] - 2026-12-15

### Added
- Pruebas E2E con mocks (`e2e/e2e.yaml`): Schemathesis prueba el contrato contra el servicio en cada PR.

## [1.2.3] - 2026-12-15

### Added
- Pruebas E2E con mocks (`e2e/e2e.yaml`): Schemathesis prueba el contrato contra el servicio en cada PR.

## [1.2.2] - 2026-12-15

### Added
- Pruebas E2E con mocks (`e2e/e2e.yaml`): Schemathesis prueba el contrato contra el servicio en cada PR.


## [1.2.0] - 2026-12-15

### Added
- Pruebas E2E con mocks (`e2e/e2e.yaml`): Schemathesis prueba el contrato contra el servicio en cada PR.

### Changed
- Contrato alineado con las validaciones del código: `name` no vacío, límites de `price`, y 400/409 documentados en `PUT /api/v1/products/{id}`.
- Imagen base fijada por digest (`FROM ...:nonroot@sha256:...`): cada actualización llega como PR de Renovate y los parches de flota son trazables.
## [1.1.0] - 2026-12-06

### Added
- API REST `/api/v1/products` (listar, obtener, crear, actualizar, eliminar) con validación y Problem Details.
- Actuator: probes de liveness/readiness y métricas Prometheus.
- OpenAPI en `/v3/api-docs` (usado por DAST).

## [1.0.0] - 2026-12-06

### Added
- API REST `/api/v1/products` (listar, obtener, crear, actualizar, eliminar) con validación y Problem Details.
- Actuator: probes de liveness/readiness y métricas Prometheus.
- OpenAPI en `/v3/api-docs` (usado por DAST).
