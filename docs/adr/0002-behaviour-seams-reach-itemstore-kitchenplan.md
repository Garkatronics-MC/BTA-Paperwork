# 0002 — Reach, ItemStore y KitchenPlan como seams dueños

**Status:** Accepted
**Date:** 2026-12-25

## Context

Las tasks y oficios repetían bucles de "caminar hasta estar cerca y poder
usar", escaneos de slots para contar/mover/insertar ítems, y decisiones de
cocina (combustible, estación, siguiente carga) mezcladas con el mundo dentro
de `CookTask`. Eso hacía las reglas difíciles de testear y los bugs se
repetían en varios archivos.

## Decision

Tres módulos concentran esas reglas detrás de interfaces angostas:

- `Reach<T>` responde `ARRIVED`/`MOVING`/`UNREACHABLE`, dueño del tile de
  aproximación, `near`+`canUse`, navegación y timeout; el acceso al mundo se
  inyecta con `Reach.Walker<T>` y `Reach.forEmployee` usa
  `EmployeeWalkValidator`. Lo consumen `Consume`, `FarmTask`, `CookTask` y
  `GuardApproach`.
- `ItemStore` expone `count`, `find`, `take`, `insert`, `insertInEmptySlot` y
  `transfer`; `ContainerItemStore` es su adapter sobre `Container`, con los
  slots del empleado y el cofre como adapters reales.
- `KitchenPlan` contiene las decisiones puras de la cocina (`decideFuel`,
  `chooseStation`, `afterLoading`, `shouldFetchMoreRaw`, `batchToInsert`,
  `isFurnaceEmpty`) sobre records de hechos; `CookTask` solo lee hechos,
  consulta el plan y ejecuta el paso.

## Consequences

- Las reglas se testean sin mundo/ticks: `KitchenPlanTest`, `ReachTest` con un
  `Walker` falso, `ItemStoreTest` con contenedores en memoria.
- Las tasks dejan de re-armar el camino a mano y de rechequear usabilidad al
  llegar; el detalle de puertas/línea de vista vive en un solo lugar.
- El dueño de cada ciclo (la task o el `CookTask`) sigue orquestando el mundo;
  los módulos no guardan estado global ni conocen oficios concretos.
