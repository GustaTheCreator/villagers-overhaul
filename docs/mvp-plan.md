# MVP plan (approved 2026-12-14)

Scope: see `PRD.md`. Minecraft 1.21.1, only NeoForge tested, `common` without loader imports (compiles against vanilla with Mojang mappings).

Assumptions: Java 21; mod ID `villagers_overhaul`; in the MVP "home" = one bed per villager, the family is just the surname.

Approach: reuse the vanilla `Brain` (write `HOME`/`JOB_SITE` from our assignments, block vanilla re-claiming, add behaviours to the `WORK` activity). Villager state via NBT mixin with a "duck" interface, in `common`.

## Steps

1. **Scaffold.** Gradle `common` + `neoforge`, Java 21. Verification: `./gradlew build`; `runClient` shows the mod; `common` does not import `net.neoforged`.
2. **Vanilla 1.21.1 AI spike** (read-only): `Villager`, `VillagerGoalPackages`, `AcquirePoi`, `SleepInBed`, `Schedule`, POIs. Result: `docs/villager-ai-hooks.md` with the injection points for sleeping, working and claiming.
3. **Identity** (in parallel with 4). `VillagerIdentity`, pure name generator (JSON in a datapack), NBT mixin, visible name. Verification: JUnit (same seed, same name; no duplicates in the village) and GameTest (name persists after save and reload).
4. **Village registry** (in parallel with 3). `VillageRegistry` (`SavedData` per level), bed→owner and workstation→owner claims, adoption of vanilla villages by scanning POIs. Verification: GameTest in a generated village, all beds registered.
5. **Assignment** (after 3 and 4). Pure algorithm: nearest free bed, workstation by profession, homeless marked. Verification: JUnit with the cases below.
6. **Application** (after 2 and 5). Write `HOME`/`JOB_SITE`, block vanilla re-claiming. Verification: GameTest where a free bed next to the villager is not used.
7. **Visible tasks** (3 in parallel, one file per profession). Farmer: takes food to the granary (vanilla already plants and harvests) [implemented only as hoe in hand + particles; transport to the granary not done]. Blacksmith: forge and anvil with particles and sound. Librarian: shelves books and reads at the bookshelf. Verification: one GameTest per profession.
8. **Persistence and config.** GameTest for save and reload; minimal config (enable/disable tasks).
9. **Closing.** `AGENTS.md` with commands, `CONTEXT.md`, Obsidian note, Graphify (code already exists).

## Edge cases (each has a test at the indicated step)

| Case | Step | Expected result |
|---|---|---|
| More villagers than beds | 5 | the surplus is marked homeless; no one shares a bed |
| Player breaks the assigned bed | 5, 6 | claim released; villager reassigned if a free bed exists, otherwise homeless |
| Player sleeps in a villager's bed | 6 | the villager does not lose it or get stuck; no exception when reassigning |
| Villager dies | 4, 5 | bed and workstation released and reassignable |
| Work block removed | 5, 6 | workstation released; the villager does not keep an invalid `JOB_SITE` |
| Villager changes profession (incl. cured zombie) | 5 | old workstation released, new workstation assigned; name and bed are kept |

## Risks

| Risk | Impact | Mitigation |
|---|---|---|
| Blocking vanilla re-claiming needs more mixins than expected | step 6 bigger; fragile across versions | spike in step 2; if large, reassess the plan before step 6 |
| ~~Multi-loader template and compiling `common` against vanilla unverified~~ | resolved 2026-12-14: see "Multi-loader base" | confirm with `./gradlew build` in step 1 |
| Indexed NeoForge documentation is for the current version, not 1.21.1 | wrong signatures (`SavedData`, `ResourceLocation`) | always confirm against 1.21.1 code |
| POI scan in adopted villages may be slow or incomplete | beds not registered | limit to loaded chunks, test in a generated vanilla village |
| NBT state via mixin is lost if the villager class changes | loss of identity | narrow "duck" interface and persistence test in step 8 |

## Reference notes (Settlements-Alpha, read 2026-12-14; for learning only, no code copied)

- **Claiming a bed:** `PoiManager.take(...)` on a free `HOME` POI, with path reachability check, then `brain.setMemory(MemoryModuleType.HOME, GlobalPos)`. Same pattern as vanilla `VillagerMakeLove.takeVacantBed`.
- **POI ticket:** `PoiManager.release(pos)` frees it. Tickets are saved with the world, so a claimed ticket never released stays stuck until the bed is broken. Always release when the villager dies or loses the bed.
- **Activity:** Settlements picks the activity every second (`ActivityArbiter`) and calls `brain.setActiveActivityIfPossible`. Reactive ones (panic, raid, bell) take priority over the daily routine, and babies use the vanilla schedule. In the MVP we do not replicate the arbiter: we keep the vanilla `Schedule` and only add behaviours to the `WORK` activity.
- **Hypothesis (spike 2026-12-14: confirmed by static reading, runtime to verify in `docs/villager-ai-hooks.md`):** if the villager has the POI ticket and the `HOME` memory, vanilla does not claim another bed. If true, the blocking mixin of step 6 may be unnecessary.
- Not in Settlements' roadmap: in-game village growth (only "Building upgrades" as an idea). They have a `WorldCalendar`/`CivilTime` for the day; I did not verify whether it has weeks or months.

## Multi-loader base (verified 2026-12-14)

- Starting point for step 1: `1.21.1` branch of [jaredlll08/MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) (CC0 licence, no restrictions; last commit 2026-10-01). Modules `common`, `fabric`, `neoforge` and `forge`; we delete `forge`, and `fabric` stays untested in the MVP.
- `common` compiles against vanilla Minecraft with ModDevGradle in "Vanilla-mode": `neoForge { neoFormVersion = ... }`, without NeoForge. For 1.21.1 the template uses `neo_form_version=1.21.1-20240808.144430`, and Parchment mappings.
- Mixins live in `common` (`compileOnly` of Sponge Mixin and MixinExtras, which both loaders already include). Each loader has its own `*.mixins.json` and declares the one from `common`.
- Loader access through services (`ServiceLoader`): interface in `common` (`platform/services/IPlatformHelper`), implementation in each loader.
- Template versions already outdated: NeoForge `21.1.80` (latest 21.1.x is `21.1.268`) and Fabric API/Loader `0.109.0`/`0.16.9`. Update in step 1 and check compatibility.
- Limit: in Vanilla-mode only `client`, `server` and `data` run; `common` logic is only tested by running the game through the `neoforge` module. Pure logic in `common` is tested with JUnit.
