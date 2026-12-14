# Villager AI: injection points (spike, step 2)

Source: static reading of the vanilla 1.21.1 sources (NeoForge). Not extracted: `PoiManager`, `Brain`, `LivingEntity.startSleeping`; anything that depends on them is marked **to verify at runtime**.

## Conclusions that change the plan

1. `AcquirePoi` for HOME only runs with HOME **absent** (`VillagerGoalPackages:46`, `AcquirePoi:38`). If we assign HOME ourselves, vanilla does not claim another bed. For the normal case the blocking mixin (step 6) is unnecessary.
2. The same applies to JOB_SITE: `AcquirePoi` requires JOB_SITE and POTENTIAL_JOB_SITE to be absent (`:43`) and only for adults.
3. Vanilla only clears HOME in 4 places (below). Instead of blocking them, our system detects HOME absent and reassigns.
4. Babies receive HOME through `VillagerMakeLove.giveBedToChild` (`:120-123`) without an extra `take`: handle in reproduction (step 6).

## When vanilla clears HOME / JOB_SITE

| Location | Condition | Effect |
|---|---|---|
| `ValidateNearbyPoi` HOME, REST prio 3 (`VillagerGoalPackages:110`; `ValidateNearbyPoi:26-32`) | within <16 blocks; bed nonexistent, or occupied by another | erase HOME (+ release if occupied) |
| `SetWalkTargetFromBlockMemory` HOME, REST (`:109`; `SetWalkTargetFromBlockMemory:39-53`) | different dimension, unreachable for >1200 ticks, or 1000 failures | release + erase |
| `Villager.die` / `thunderHit` (`Villager:653-669`, `:836`) | death | `releaseAllPois` (releases tickets, does not erase memory) |
| `ValidateNearbyPoi` JOB_SITE, CORE (`:37`) | workstation does not match profession | erase |
| `ResetProfession` (`:14-24`) | JOB_SITE absent, xp 0, level ≤1 | profession NONE + `refreshBrain` |
| `PoiCompetitorScan.selectWinner` (`:52`) | two villagers compete for the workstation | erase JOB_SITE of the loser, no release |

Case: player sleeping in the villager's bed: `ValidateNearbyPoi` erases HOME and releases the ticket. Reassign another bed.
Two villagers with the same HOME: the second is erased and the release frees a ticket still in use. Never assign the same bed to two villagers.

## Sleep

`SleepInBed` (`:28-49`): requires HOME present, 100-tick cooldown, block in `BlockTags.BEDS`, not `OCCUPIED`, villager within 2.0 of the centre. It does not query the `PoiManager`; occupancy comes from the block state. `stop` applies a 40-tick cooldown.

## Schedule and activities

- `Schedule.VILLAGER_DEFAULT` (`schedule/Schedule:24-30`): IDLE 10, WORK 2000, MEET 9000, IDLE 11000, REST 12000. Baby: IDLE 10, PLAY 3000, IDLE 6000, PLAY 10000, REST 12000.
- Registration in `Villager.registerBrainGoals` (`Villager:229-259`). WORK only activates with JOB_SITE present (`:235-240`). CORE always active (`:243`).
- WORK = `VillagerGoalPackages.getWorkPackage` (`:53-82`): `WorkAtPoi`, `StrollAroundPoi`, `HarvestFarmland`, `SetWalkTargetFromBlockMemory(JOB_SITE)`.
- `refreshBrain` (`Villager:222-227`) runs on age change, on NBT load and on profession reset/assign. Whether memories survive: **to verify** (depends on `Brain`).

## Injection points (mixins in `common`)

| Need | Target | Note |
|---|---|---|
| (a) extra behaviours in WORK | `VillagerGoalPackages.getWorkPackage` (`:53`), `@ModifyReturnValue` | per profession; the behaviours must read the villager's profession/JOB_SITE |
| (a) per-entity alternative | `Villager.registerBrainGoals` (`:229`), around `addActivityWithConditions(WORK…)` | |
| (b) block acquisition (only if needed) | `Villager.registerBrainGoals` around `getCorePackage` (`:243`), or `VillagerGoalPackages.getCorePackage` (`:28`) | probably unnecessary (conclusion 1) |
| (c) server tick code | `Villager.customServerAiStep` (`:278`), `@Inject` HEAD or TAIL | `tick()` (`:319`) also runs on the client: avoid |

Mojmap/Parchment names (`common` compiles against these). Mixins live in `common`, without loader imports; each loader only references the `*.mixins.json`.

## To verify at runtime (practical spike, start of step 6)

1. `PoiManager.take(HOME, …)` + `setMemory(HOME)`: does another villager not receive the same bed? (`VillagerMakeLove.takeVacantBed` uses `take`).
2. Do HOME/JOB_SITE memories survive `refreshBrain` and world reload?
3. Broken bed: is the ticket released without an explicit `release`?
4. `PoiCompetitorScan`: does the lost workstation keep a stuck ticket?
