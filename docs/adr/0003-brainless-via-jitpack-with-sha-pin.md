# 0003 — Consumo de Brainless por JitPack con pin a SHA como fallback

**Status:** Accepted
**Date:** 2026-12-25

## Context

Paperwork depende de Brainless (`com.github.Garkatronics-MC:BTA-Brainless`)
para cerebro, drives y tasks. Brainless se publica por tags en GitHub y JitPack
construye el artefacto; JitPack puede demorar o no reconocer un tag recién
creado aunque el commit ya esté en GitHub.

## Decision

- Declarar Brainless en `gradle/libs.versions.toml` (`brainless`) y resolverlo
  exclusivamente desde JitPack (`build.gradle.kts`).
- Cuando un tag nuevo no resuelve (`Tag or commit not found`), pinear el SHA
  completo del commit en `gradle/libs.versions.toml`; el pin actual es
  `4786370724984ec44fe9101ba520c5b2f01bc6df`. El SHA es inmutable y el primer
  fetch dispara la build de JitPack (1–2 min).
- Iterar localmente con `publishToMavenLocal` de Brainless más `mavenLocal()` o
  un composite build temporal; nunca commitear repos o paths locales.
- Verificar Paperwork con `just test`/`./gradlew test`. Si Brainless eliminó un
  helper público que Paperwork usa, restaurarlo en Brainless con un test en vez
  de reescribir Paperwork.
- Mantener Pathetic y Jackson sincronizados entre los `gradle/libs.versions.toml`
  de ambos repos.

## Consequences

- Los builds son reproducibles y no dependen de un tag mutable.
- Un bump de Brainless puede requerir un paso manual (cambiar al SHA) cuando
  JitPack todavía no ve el tag.
- El procedimiento completo y la URL de estado de JitPack viven en
  `docs/agents/brainless.md`.
