# Brainless API

How BTA-Paperwork consumes **Brainless** (`../BTA-Brainless`) and how to change or
verify that dependency without guessing.

## How Paperwork consumes Brainless

- Paperwork declares Brainless in `gradle/libs.versions.toml` (`brainless`) and
  resolves it from JitPack (`com.github.Garkatronics-MC:BTA-Brainless`), with an
  exclusive JitPack repository in `build.gradle.kts`.
- The current pin is a full commit SHA:
  `4786370724984ec44fe9101ba520c5b2f01bc6df` (Brainless `v1.5.0-pre6` snapshot
  tick and action tasks). JitPack built that commit; the pin is immutable.
- Paperwork also pins **Pathetic** (`pathetic = "5.5.2"`) directly; keep it in
  sync with Brainless's `gradle/libs.versions.toml`. Brainless additionally
  pins **Jackson** (`jackson = "2.18.2"`); keep that version in sync between both
  `gradle/libs.versions.toml` files as well.
- Paperwork's brain wiring lives in `EmployeeBrain` (composition seam),
  `EmployeeJob` and its job agents (`PlainJob`, `FarmerJob`, `ChefJob`,
  `GuardJob`) plus the tasks in `core/ai/tasks`.

## Updating Brainless

1. Push the Brainless commit (and tag if releasing) first.
2. If JitPack resolves the tag, set `brainless` to the tag in
   `gradle/libs.versions.toml`.
3. JitPack can lag or return `Tag or commit not found: <tag>` for a fresh tag
   even though GitHub already has it. When that happens, pin the full commit
   SHA instead (for example `4786370724984ec44fe9101ba520c5b2f01bc6df`). It is
   immutable; the first fetch of a new SHA triggers a JitPack build that can
   take 1–2 minutes. The build state is visible at
   `https://jitpack.io/api/builds/com.github.Garkatronics-MC/BTA-Brainless/<version>`.
4. Verify Paperwork downstream (`just test` or
   `nix develop --command ./gradlew test`). Compilation failures list the
   public API that moved or was removed.

## Iterating locally before publishing

- Publish Brainless to the local Maven repository
  (`./gradlew publishToMavenLocal` in `../BTA-Brainless`) and temporarily resolve
  Brainless from `mavenLocal()` in Paperwork, or use a temporary Gradle composite
  build. Never commit local paths or local-only repositories; revert to the
  JitPack coordinates before committing.
- Verify Paperwork's build before pushing a Brainless change that touches public
  API.

## When a removed helper is still used downstream

Brainless's deletion test can call an API dead while Paperwork still uses it.
That is a compatibility signal, not a reason to rewrite Paperwork: restore the
public helper in Brainless and add a Brainless test covering it. This already
happened with `Temperament.extend()`, `layerFirst()`, `declaredDrives()` and
`getNodes()`, restored in Brainless `5344959` for Paperwork's job extension
composition.

## Related docs

- Brainless mirror: `../BTA-Brainless/docs/agents/downstream.md`.
- Release tags and JitPack builds: check GitHub tags on
  `Garkatronics-MC/BTA-Brainless` and the JitPack build API above.
