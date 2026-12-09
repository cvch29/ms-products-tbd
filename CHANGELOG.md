# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).
El pipeline toma la versión del **primer encabezado versionado** de este archivo.

## [Unreleased]

## [1.0.1] - 2026-12-09

## [1.0.0] - 2026-12-06

### Added
- API REST `/api/v1/products` (listar, obtener, crear, actualizar, eliminar) con validación y Problem Details.
- Actuator: probes de liveness/readiness y métricas Prometheus.
- OpenAPI en `/v3/api-docs` (usado por DAST).
