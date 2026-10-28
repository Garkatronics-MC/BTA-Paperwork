# 03: Migrate FarmerAgent to the EmployeeBrain builder

**What to build:** The farmer builds its agent through the single builder plus its own extension object (work drive, `goto_farm`/`farm` actions and goal binding). Farming behaviour — harvest then sow — stays identical.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] The farmer agent is composed by the single builder with a farmer extension object.
- [ ] The farmer keeps its work drive and its `goto_farm`/`farm` task mapping.
- [ ] Farming still works end-to-end (walk to the farm area, harvest, sow).
