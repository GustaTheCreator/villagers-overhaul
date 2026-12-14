# Context
Updated: 2026-12-14
## Goal now
MVP defined (see `PRD.md`): names, own house/bed and a daily schedule with 3 professions, NeoForge only.
## Status (done / in progress / blocked)
- Done: vision, pillars, architecture and initial decisions (see `docs/decisions.md`); Obsidian note `PersonalProjects/Minecraft/Villagers Overhaul`.
- Done: step 1 (Gradle scaffold `common` + `neoforge`, `./gradlew build` OK on JDK 21, mod loads on a NeoForge server). Private repo: https://github.com/GustaTheCreator/villagers-overhaul (branch `main`).
- Done: steps 3-8 in minimal form: names (CustomName), VillageRegistry, BedAssigner (mixin on Villager), WorkTasks (tool + effects), `workTasks` config; 6 GameTests + JUnit pass.
- Done: step 2 (static spike, `docs/villager-ai-hooks.md`): with HOME/JOB_SITE assigned by us, vanilla does not claim others; a blocking mixin is probably unnecessary.
## Next steps
Plan approved in `docs/mvp-plan.md` (steps, edge cases, risks). Next: step 9 (closing) and the missing checks (see Gotchas). Requires JDK 21 (the system JDK 25 has not been tested).
## Open questions
- None for the MVP.
## Gotchas
- Simulation runs only with loaded chunks: catch-up is needed when the village loads.
- Vanilla AI manages beds, work and trades; parts will need replacing through mixins/events.
- To verify: vanilla AI active with a free bed next to it (the GameTests use villagers without AI); persistence after reload; tasks only tested with the WORK activity forced; no visual check in-game.
- Farmer: no food transport to the granary.
