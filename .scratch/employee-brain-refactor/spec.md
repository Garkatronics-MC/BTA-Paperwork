# EmployeeBrain: consolidar la composición del agente

## Problem Statement

Añadir o cambiar un job de empleado (plain, farmer, chef, guard) obliga a duplicar ~15 líneas de cableado (`Psyche → GoapArbiter → Agent → traits.set → stats.set`) en cuatro clases `*Agent`. La especialización está repartida en cuatro puntos de extensión sueltos y en un template mutable que hay que copiar para no filtrar drives. Eso hace que cada job nuevo sea propenso a errores y difícil de testear.

## Solution

Un único seam de composición (`EmployeeBrain`): los jobs declaran solo sus extensiones (drives/acciones/goals/tasks extra) y el builder compone el `Agent` una sola vez.

## User Stories

1. As a mod developer adding a new employee job, I want a single builder that composes the agent, so that I don't copy-paste the Psyche/Arbiter/Agent wiring.
2. As a developer, I want the job's extensions declared in one place, so that I can see what a job adds without reading four methods.
3. As a developer, I want the shared employee temperament to be immutable-by-default, so that a job cannot leak its drives into plain employees.
4. As a developer, I want the task mapping to fall back to the base employee tasks, so that a job overrides only the actions it owns.
5. As a developer, I want the existing pure drive tests to keep passing, so that the refactor is behavior-preserving.

## Implementation Decisions

- Introducir una función de composición única que construye el `Agent` a partir de `mob`, `traits`, `stats`, `stations` y un objeto de extensión del job.
- El objeto de extensión lleva: capas/mixes extra de temperament, acciones extra de planner, bindings extra de goals y un mapa parcial de tasks con fallback a las tasks base.
- Los cuatro puntos de extensión públicos del agente empleado se retiran o se reducen a helpers privados usados solo por el builder.
- `EmployeeStations`, `EmployeeStats` y `EmployeeTraits` quedan igual: ya son los inputs que consume el builder.
- Los detalles de construcción del `Agent` (Psyche, GoapArbiter, `Timer.fromTicks(3)`) viven en un solo sitio.
- Las llamadas `traits.set(agent)` y `stats.set(agent)` se mueven al builder único.
- Brainless no se modifica: la fricción es de Paperwork.

## Testing Decisions

- Refactor que preserva comportamiento: los tests puros de temperament existentes deben pasar sin cambios.
- Testear en el seam del `Psyche`/temperament (sin `World`), que es la superficie de test existente.
- Añadir un test que verifique que una extensión de job aparece en el cerebro compuesto y no se filtra al template base.

## Out of Scope

- Arreglar el bug de socialización (diagnóstico en curso).
- Pathfinding (candidato F).
- Partir `MobEmployee` (candidato A).
- Los valores temporales de "aburrimiento".

## Further Notes

- Corresponde al candidato B de la revisión de arquitectura.
