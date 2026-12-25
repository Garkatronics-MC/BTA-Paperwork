# Glosario

Términos del dominio de BTA-Paperwork. Los nombres en `código` son los
identificadores reales del repo; usar estos términos y no sinónimos distintos.

## Empleados y oficios

- **Employee / MobEmployee** — el empleado (`MobEmployee`): la entidad base
  agnóstica de oficio con inventario, armadura, zonas (`workArea`, `restArea`,
  `foodArea`, `homeArea`), stats, traits, cerebro y HUD. "Empleado" es la
  instancia; "oficio" es el `EmployeeJob` que la especializa.
- **EmployeeJob (oficio)** — estrategia singleton sin estado mutable que
  implementa un oficio (`PlainJob`, `FarmerJob`, `ChefJob`, `GuardJob`). Tres
  hooks requeridos: `id()`, `buildAgent(...)`, `createState()`. El resto son
  defaults con foco: `hasWorkplace()`, `uniformTexture()`, `accessories()`,
  `modelSpec()`, `stations()`, `recharge()`, `sense()`, `work()`,
  `missingStationAlert()`, `clearStations()`, `missingZoneItems()`,
  `workAreaReport()`, `hasWorkToDo()`, `heldItem()`, `interactItem()`,
  `onJobChanged()`, `onStateLoaded()`, `onInventoryCleared()`.
- **EmployeeJobState (JobState)** — estado mutable por empleado que el oficio
  crea con `createState()` y guarda el `EmployeeRecord`: `ChefJobState` (fase y
  cofres de cocina), `GuardJobState` (arma y objetivo ignorado),
  `FarmerJobState` (vacío: la parcela es el `workArea` base).
- **EmployeeJobs** — registro de oficios; dueño de los ids (`plain`, `farmer`,
  `chef`, `guard`), del alta `registerBuiltInJobs()` y del orden del ciclo
  (`nextJobId`). Un id desconocido falla con excepción, nunca cae a plain.
- **EmployeeBrain** — único seam de composición del cerebro: `compose(mob,
  traits, stats, stations, Extension)` construye el `Agent` de Brainless a
  partir de una copia fresca del `Temperament` base más la `Extension` del
  oficio. También expone `temperament(Consumer)` para tests puros.
- **Extension** — lo extra que aporta un oficio al `EmployeeBrain`:
  `temperament` (capas/mixes), `actions`, `goals` (fallback de `DriveGoals`) y
  `tasks` (reemplazo de la task de una acción por id conservando su spec).
  Se arma con `Extension.builder()`; `Extension.NONE` es el empleado plain.
- **EmployeeTraits** — rasgos inmutables del empleado (`social`, `brave`,
  `hardworking`, `lazy`, en [0.3, 1.0]): `declare(InputBuilder)` registra las
  entradas y `addTo(Snapshot.Builder)` las escribe cada tick.
- **EmployeeStats** — mediciones mutables volátiles (`hunger`, `fatigue`,
  `work`, `loneliness`, `danger`, `health`, en [0, 1]): `tick()` aplica deriva,
  `eat/rest/chat/restoreWork` rechargable y `addTo(Snapshot.Builder)` las publica.
- **EmployeeStations** — record de `Supplier` de anclas del mundo (`foodPlace`,
  `foodSource`, `restPlace`, `workPlace`); `none()` y `withWorkPlace(...)`.
- **EmployeeRecord** — dueño de lo que el empleado recuerda entre recargas:
  apariencia (`Woman`, `HairStyle`) y el hook único de guardado/carga del
  `EmployeeJobState` (`saveTo(tag, jobState)`, `loadFrom(tag, fallback,
  jobState)`), más `encode/decode` de enums para el sync.
- **EmployeeSyncLayout** — asigna los slots de `entityData` en orden desde un
  cursor (nada de números a mano) y reserva bytes genéricos de job
  (`JOB_DATA_SLOTS`, `jobDataStart`).
- **EmployeeHudState** — estado puro de la HUD (alerta, estado, emoción,
  progreso): `compute(Conditions)` en el servidor y `Encoded`/`fromOrdinals`
  para el cable.
- **EmployeeModelSpec / EmployeeAccessory** — presentación pura del oficio:
  huesos visibles/poseídos y accesorios con su modelo/textura; `uniformTexture()`
  decide el uniforme.
- **EmployeeDoors** — helper de puertas: `openAround` abre puertas de madera/
  vidrio cerca del cuerpo y `guideThrough` desliza al empleado por el hueco.
- **EmployeePathfinding** — configuración de Pathetic que reemplaza el
  navegador del empleado (vía `MobNavigatorMixin`).

## Brainless

- **Agent / AgentMob** — el agente de Brainless y el mob que lo hospeda; el
  empleado es un `AgentMob` con un `Agent` cacheado que se reconstruye al
  cambiar de oficio (`AgentResetter`).
- **MobBody** — la vista del cuerpo que usan las tasks (`navigateTo`, `near`,
  cuerpo físico).
- **Temperament / Psyche** — plantilla compilada de drives, capas/mixes e
  inputs (`Temperament`, inmutable una vez compilada) y su instancia en
  ejecución (`Psyche`); el `EmployeeBrain` copia la base con `extend()` antes
  de aplicar cada oficio.
- **Snapshot** — foto por tick de los inputs (`Snapshot.Builder`): la arma
  `MobEmployee.addSenses` con traits, stats y `job().sense(...)`, y la leen
  drives y acciones.
- **Drive / DriveGoals** — pulsiones (`Drives`, `PaperworkDrives.WORK/SOCIAL`) y
  el mapeo pulsión → `Goal`.
- **GoapAction / GoapPlanner / Goal** — acciones con precondición, efecto y
  costo, planificador GOAP y metas.
- **Task / TaskStatus** — unidad ejecutable de una acción (`RUNNING`,
  `SUCCESS`, `FAILURE`); las tasks del mod viven en `core/ai/tasks` y en los
  oficios.

## Navegación y alcance

- **Reach** — módulo genérico `Reach<T>` que responde `ARRIVED`, `MOVING` o
  `UNREACHABLE`; es dueño del tile de aproximación, `near`+`canUse`, la
  navegación y el timeout. El acceso al mundo se inyecta con `Reach.Walker<T>`
  (`Reach.forEmployee(...)` usa `EmployeeWalkValidator`). Lo usan `Consume`,
  `FarmTask`, `CookTask` y `GuardApproach`.
- **EmployeeWalkValidator (WalkValidator)** — `ValidationProcessor` de Pathetic
  y helpers estáticos: `isWalkable(world, tile)`, `approachTo(world, target)`
  (tile caminable con línea de vista) y `canUse(...)`.
- **LineOfSight** — `clear(world, from, to)` sobre colisión de bloques.
- **Goto** — task de caminar a un tile fijo (`toFood`, `fromArea`); `workTarget`
  elige un tile caminable dentro del área cuando el centro no lo es.

## Inventario

- **ItemStore (módulo de inventario)** — interfaz dueña de las reglas de
  inventario: `count`, `find`, `take(kind, max)`, `insert(stack)` (muta el
  stack y devuelve lo insertado), `insertInEmptySlot(stack)` y
  `transfer(from, to, kind, max)`. `ItemStore.of(Container)` devuelve el
  adapter `ContainerItemStore`; los slots del empleado (`ContainerMob`) y un
  cofre (`TileEntityChest`) son los dos adapters reales.
- **ContainerMob** — `Container` del inventario del empleado con save/load NBT.

## Cocina

- **KitchenPlan** — decisiones puras del ciclo de cocina, sin mundo ni mob:
  `FuelFacts`/`FuelStep`/`decideFuel`, `StationKind`/`chooseStation`,
  `NextAfterLoad`/`afterLoading`, `shouldFetchMoreRaw`, `batchToInsert`,
  `isFurnaceEmpty` y `BATCH_PER_FURNACE`.
- **CookTask** — ejecutor de la máquina de fases de la cocina (`Phase`); lee
  hechos, pide decisiones a `KitchenPlan`, camina con `Reach` y guarda el
  estado en `ChefJobState`.

## Persistencia

- **PosNbt** — codec único de posiciones (`writePos/readPos`) y áreas
  (`writeArea/readArea`) en tags NBT.
- **SavedEntityNbt** — captura una entidad (clase + NBT) y la recrea por
  reflexión; lo usan `EntityCardboardBox` y `CarriedEntity`.

## Zonas y asientos

- **PoscArea.Area2D / Area3D** — área marcada por esquinas (`a`, `b`),
  `center()`, `contains()`.
- **BoxSize** — tamaño de caja de cartón (slots, escala, peso máximo, offsets).
- **Food (seam)** — `nearestChest`, `approachTo`, `eatFrom`; la implementación
  `ChestFood` vive en `MobEmployee`.

## Entornos

- **TestWorld / TestEmployee** — fixtures de test (`src/test/java/deus/paperwork/support`):
  mundo mínimo con chunks en memoria y empleado que teletransporta al navegar.
