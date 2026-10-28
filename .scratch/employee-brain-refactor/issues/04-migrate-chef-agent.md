# 04: Migrate ChefAgent to the EmployeeBrain builder

**What to build:** The chef builds its agent through the single builder plus its own extension object (work drive, `goto_kitchen`/`kitchen` actions and goal binding). Cooking behaviour — find a cook station and smelt/cook — stays identical.

**Blocked by:** 01

**Status:** resolved

- [x] The chef agent is composed by the single builder with a chef extension object.
- [x] The chef keeps its work drive and its `goto_kitchen`/`kitchen` task mapping.
- [x] Cooking still works end-to-end (walk to the kitchen, cook from a stocked chest).
