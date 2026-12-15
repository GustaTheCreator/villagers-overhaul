# AGENTS.md
## Project
Minecraft mod (NeoForge + Fabric) that brings villagers to life: names, their own house/bed, routines, calendar and a village that evolves.
## Commands
- Install: JDK 21 in `JAVA_HOME` (tested; the system JDK 25 has not been tested); the `./gradlew` wrapper downloads the rest
- Run: `./gradlew :neoforge:runClient` (or `:neoforge:runServer`; the `neoforge/run/` folder is local and ignored)
- Test: `./gradlew build` (must pass before a task is done) + `./gradlew :neoforge:runGameTestServer` (GameTests; close any runServer first, it locks the world); JUnit in `common`
## Conventions
- Language/stack: Java, multi-project Gradle (`common`, `neoforge`; `fabric` comes later); Minecraft 1.21.1
- `common` has no NeoForge/Fabric imports; the loader only registers (entities, events, config, networking, data).
- Content (professions, routines, traits, names, blueprints, events) lives in JSON/datapack.
- Naming, formatting, dependency rules: follow existing code; TODO
## Boundaries
- Never: commit secrets, edit generated files, add deps without asking
## Pointers
PRD.md (what/why) · ARCHITECTURE.md (how) · DESIGN_SYSTEM.md (UI) · CONTEXT.md (state) · docs/decisions.md (why we chose)
Project skills (`.agents/skills/`): villagers-gametest · villagers-client-test · villagers-content · villagers-board-assets · villagers-loader-parity
