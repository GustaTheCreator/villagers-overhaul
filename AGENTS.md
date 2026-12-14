# AGENTS.md
## Project
Mod de Minecraft (NeoForge + Fabric) que dá vida aos villagers: nomes, casa/cama próprias, rotinas, calendário e vila que evolui.
## Commands
- Install: JDK 21 em `JAVA_HOME` (testado; o JDK 25 do sistema não foi testado); o wrapper `./gradlew` descarrega o resto
- Run: `./gradlew :neoforge:runClient` (ou `:neoforge:runServer`; a pasta `neoforge/run/` é local e ignorada)
- Test: `./gradlew build` (must pass before a task is done) + `./gradlew :neoforge:runGameTestServer` (GameTests; fechar antes qualquer runServer, bloqueia o mundo); JUnit em `common`
## Conventions
- Language/stack: Java, Gradle multi-projeto (`common`, `neoforge`; `fabric` entra depois); Minecraft 1.21.1
- `common` sem imports de NeoForge/Fabric; o loader só regista (entidades, eventos, config, rede, dados).
- Conteúdo (profissões, rotinas, traços, nomes, blueprints, eventos) em JSON/datapack.
- Naming, formatting, dependency rules: follow existing code; TODO
## Boundaries
- Never: commit secrets, edit generated files, add deps without asking
## Pointers
PRD.md (what/why) · ARCHITECTURE.md (how) · DESIGN_SYSTEM.md (UI) · CONTEXT.md (state) · docs/decisions.md (why we chose)
