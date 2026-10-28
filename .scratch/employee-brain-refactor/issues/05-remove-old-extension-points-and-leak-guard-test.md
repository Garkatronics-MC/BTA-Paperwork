# 05: Remove the old extension points and add the leak-guard test

**What to build:** Delete (or reduce to private helpers) the four public extension points now that every job builds through the single builder. Add a regression test proving a job's drives/actions do not leak into the shared employee template.

**Blocked by:** 02, 03, 04

**Status:** ready-for-agent

- [ ] The four public extension points are removed or made private to the builder.
- [ ] The shared employee temperament cannot be mutated by a job extension (immutable-by-default).
- [ ] A new pure test proves a job extension appears in its own composed brain and does not leak into the base template.
- [ ] All existing pure drive tests (`SocialDriveTest`, `EmployeeNeedsTest`, `GuardDriveTest`) pass.
- [ ] `./gradlew test` is green for the employee drive tests.
