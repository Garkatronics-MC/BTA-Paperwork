# 02: Migrate GuardAgent to the EmployeeBrain builder

**What to build:** The guard builds its agent through the single builder plus its own extension object (combat drives, actions and goal bindings). The guard's behaviour — melee/ranged drive selection, weapon reach and its task overrides — stays identical.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] The guard agent is composed by the single builder with a guard extension object.
- [ ] The guard keeps its combat drives and its `approach`/`strike` task overrides.
- [ ] `GuardDriveTest` still passes unchanged.
