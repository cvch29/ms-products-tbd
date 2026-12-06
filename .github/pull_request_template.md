<!--
Título obligatorio:  tipo(scope opcional): asunto en minúscula [PROJ-123]
  tipos: feat | fix | docs | style | refactor | perf | test | build | ci | chore | revert
  ej.:   feat(api): agrega búsqueda por sku [PROD-42]
Rama:  feature/PROD-42-busqueda-sku  ->  main   (TBD: ramas cortas, < 2 días)
-->
## Descripción
<!-- Qué cambia y por qué. -->

## Tipo de cambio
- [ ] feat · nueva funcionalidad (detrás de feature flag si no está completa)
- [ ] fix · corrección
- [ ] refactor / perf / chore
- [ ] Breaking change (requiere versión MAJOR en CHANGELOG)

## Impacto
<!-- Ambientes, contratos de API, configuración, datos. -->

## Evidencia
<!-- Pruebas locales, capturas, enlace a run. -->

## Checklist
- [ ] Entrada en `CHANGELOG.md` bajo `[Unreleased]` (obligatorio)
- [ ] Pruebas unitarias agregadas/actualizadas (obligatorio)
- [ ] Sin secretos ni datos sensibles en el código (obligatorio)
- [ ] Features de regresión actualizados en platform-testing-automation si cambia la API
