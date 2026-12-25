# 0001 — Cerebro de empleado compuesto por EmployeeBrain + Extension

**Status:** Accepted
**Date:** 2026-12-25

## Context

Cada oficio (plain, farmer, chef, guard) comparte el mismo empleado base (vida,
comer, dormir, vagar, pelear) y solo agrega o ajusta comportamiento. Antes cada
oficio copiaba el cableado `Psyche -> GoapArbiter -> Agent` y sus drives, con
riesgo de filtrar estado entre oficios.

## Decision

`EmployeeBrain` es el único seam de composición: `compose(mob, traits, stats,
stations, Extension)` arma el `Agent` a partir de una copia fresca del
`Temperament` base, a la que aplica la `Extension` del oficio. Una `Extension`
solo aporta capas de temperamento, acciones extra, goals de respaldo y
reemplazos de tasks por id (conservando el spec del planner). Los oficios son
singletons sin estado mutable; el estado por mob vive en `EmployeeJobState`.

## Consequences

- Agregar o cambiar un oficio no toca el cableado del cerebro ni duplica drives.
- El `Temperament` base es inmutable: una extensión no puede filtrarse a los
  empleados plain.
- Los tests de drives pueden ejercitar el temperamento puro sin un `World`
  (`EmployeeBrain.temperament(Consumer)`).
- El `EmployeeBrain` no conoce oficios concretos; cualquier dato que un oficio
  necesite entra por la `Extension` o por los hooks de `EmployeeJob`.
