# 01: Introduce the EmployeeBrain builder

**What to build:** A single composition seam that builds the plain employee's `Agent` from the mob, traits, stats, stations and a job-extension object. The four existing public extension points become thin wrappers delegating to the new builder, so the guard, farmer and chef still compile and behave exactly as before.

**Blocked by:** None (can start immediately)

**Status:** resolved

- [x] The plain employee's agent is built through the single new builder.
- [x] The extension object carries temperament layers/mixes, planner actions, goal bindings and a partial task map with fallback to the base employee tasks.
- [x] `traits.set(agent)` and `stats.set(agent)` happen inside the builder, not in each job agent.
- [x] The guard, farmer and chef still build and run unchanged through the wrapper extension points.
- [x] Existing pure drive tests (`SocialDriveTest`, `EmployeeNeedsTest`) still pass.
