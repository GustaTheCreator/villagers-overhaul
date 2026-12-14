# Context
Updated: 2026-12-14
## Goal now
MVP defined (see `PRD.md`): names, own house/bed and a daily schedule with 3 professions, NeoForge only.
## Status (done / in progress / blocked)
- Done: vision, pillars, architecture and initial decisions (see `docs/decisions.md`); Obsidian note `PersonalProjects/Minecraft/Villagers Overhaul`.
- Done: step 1 (Gradle scaffold `common` + `neoforge`, `./gradlew build` OK on JDK 21, mod loads on a NeoForge server). Private repo: https://github.com/GustaTheCreator/villagers-overhaul (branch `main`).
- Done: steps 3-8 in minimal form: names (CustomName), VillageRegistry, BedAssigner (mixin on Villager), WorkTasks (tool + effects), `workTasks` config; 12 GameTests + JUnit pass (incl. broken bed, dead villager, vanilla AI, persistence, real-schedule farmer hauling).
- Done: step 2 (static spike, `docs/villager-ai-hooks.md`): with HOME/JOB_SITE assigned by us, vanilla does not claim others; a blocking mixin is probably unnecessary.
## Next steps
Plan approved in `docs/mvp-plan.md` (steps, edge cases, risks). Next: remaining edge cases (work block removed, profession change, player in bed), then post-MVP (calendar, village growth, Fabric). Requires JDK 21 (the system JDK 25 has not been tested).
## Open questions
- None for the MVP.
## Gotchas
- Simulation runs only with loaded chunks: catch-up is needed when the village loads.
- Vanilla AI manages beds, work and trades; parts will need replacing through mixins/events.
- To verify: no visual check in-game of the work effects (needs `runClient`).
- Job-site claims (`VillageRegistry.sites`) exist but are not assigned yet.
