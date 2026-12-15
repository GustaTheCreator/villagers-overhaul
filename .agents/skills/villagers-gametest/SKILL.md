---
name: villagers-gametest
description: "Write or run GameTests and JUnit tests in villagers-overhaul: test setup, shared-village isolation, cleanup, flaky-test checks. Use for \"add a GameTest\", \"run the GameTests\", \"test flakes\", \"edge case test\" in this repo. Not for real-client checks (villagers-client-test) or finding a bug's cause (debug)."
---

1. **Env**: Git Bash, `export JAVA_HOME="$(cygpath -w ~/.gradle/jdks/eclipse_adoptium-21-amd64-windows.2)"`. Close any `runServer` first (it locks the world).
2. **Commands**: `./gradlew build` (compiles all, JUnit in `common`, pure logic, no MC bootstrap) and `./gradlew :neoforge:runGameTestServer` (GameTests in `neoforge/.../gametest/`: `RoutineGameTests`, `BedGameTests`, `DonationEdgeGameTests`, `BuilderEdgeGameTests`).
3. **New test**: `@GameTest(template = "empty", batch = "<unique>", timeoutTicks = N)`, class `@GameTestHolder(Constants.MOD_ID)` + `@PrefixGameTestTemplate(false)`. First line: `Fresh.registry(h);`. All structures sit inside one 80-block village radius: without it tests share villages, stock, beds and POIs and flake.
4. **Cleanup** in the same test: drain `reg.stockOf(village)`, restore `Settings.*` and `level.setDayTime`, remove blocks you placed outside the test box, discard villagers teleported out of it, clear `reg.buildSitesOf(village)`.
5. **Don't assume numbers**: compute needs from `VillageStats.compute` and `VillageNeeds`; menu actions through `BoardMenu.open(...)` and `menu.clicked(...)`. A cursor click moves the whole stack into the donation slot (surplus stays there until the menu closes).
6. **Logic without Minecraft** goes to `common/src/test` (JUnit), not a GameTest.
7. **Flaky check**: run the GameTest task 5 times in a row; all must pass before the test counts. Record the cause of any flake in `docs/decisions.md`.

Handoff: real client, screenshots, Prism/Docker → `villagers-client-test` (process: personal `mod-testing`); failing test with unknown cause → `debug` then `fix`; test-first work → `tdd`.
