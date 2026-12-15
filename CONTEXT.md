# Context
Updated: 2026-12-14
## Goal now
MVP defined (see `PRD.md`): names, own house/bed and a daily schedule with 3 professions, NeoForge only.
## Status (done / in progress / blocked)
- Done: vision, pillars, architecture and initial decisions (see `docs/decisions.md`); Obsidian note `PersonalProjects/Minecraft/Villagers Overhaul`.
- Done: step 1 (Gradle scaffold `common` + `neoforge`, `./gradlew build` OK on JDK 21, mod loads on a NeoForge server). Private repo: https://github.com/GustaTheCreator/villagers-overhaul (branch `main`).
- Done: steps 3-8 in minimal form: names (CustomName), VillageRegistry, BedAssigner (mixin on Villager), WorkTasks (tool + effects), `workTasks` config; 16 GameTests + JUnit pass (beds, job sites, profession change, occupied bed, vanilla AI, persistence, farmer hauling).
- Done: step 2 (static spike, `docs/villager-ai-hooks.md`): with HOME/JOB_SITE assigned by us, vanilla does not claim others; a blocking mixin is probably unnecessary.
- Done post-MVP (all on main): calendar (`/villagers date`), village stats + stock + needs (`/villagers village`, `/villagers donate`), marked locations and weighted gatherings (`/villagers location`); 37 GameTests + JUnit pass.
## Next steps
Open design questions are in `docs/open-decisions.md` (Town Hall block, traits/family, reputation, construction, catch-up).
Plan approved in `docs/mvp-plan.md` (steps, edge cases, risks). Next: post-MVP (calendar, village growth); Fabric module builds but is untested at runtime. Requires JDK 21 (the system JDK 25 has not been tested).
## Open questions
- None for the MVP.
## Gotchas
- Simulation runs only with loaded chunks: catch-up is needed when the village loads.
- Vanilla AI manages beds, work and trades; parts will need replacing through mixins/events.
- Real vanilla village (Docker client, 2026-12-14): 9 villagers all named, 9 distinct HOMEs, all asleep at their own bed at night, job sites distinct.
- Work effects (tools, particles) verified in a real NeoForge client via Docker + HeadlessMc on 2026-12-14 (farmer hoe + green particles, librarian book, smith pickaxe + flame/smoke); no sound check (the container has no audio).
- Job sites: one villager per workstation (SiteAssigner).
