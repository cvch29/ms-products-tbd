# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).
El pipeline toma la versión del **primer encabezado versionado** de este archivo.

## [Unreleased]

### Added
- `slug` en la respuesta de producto, generado con `Slugs.slugify` de `lib-commons` 0.2.0.

### Changed
- El SKU se normaliza con `Skus.normalize` de `lib-commons` antes de guardarlo y de validar duplicados.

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
