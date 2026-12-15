# Villagers Overhaul

A Minecraft 1.21.1 mod that gives villagers a life, inspired by Skyrim and Red Dead Redemption 2. Villagers have names, their own bed, daily routines, a calendar and a village that repairs, feeds and grows itself.

> **Early development.** The features below work and are tested, but the mod has had little play-testing. Expect rough edges; issues and ideas are welcome.

## Compatibility

| Loader | Minecraft | Status |
|---|---|---|
| NeoForge 21.1 | 1.21.1 | Tested: JUnit tests and GameTests. |
| Fabric (Fabric API 0.116.19) | 1.21.1 | Build only. Gameplay not yet verified (see [Fabric](#fabric)). |
| Any other loader | any | Untested. |
| Any other Minecraft version | any | Untested. The build targets 1.21.1 only. |

## Features

### Villagers
- **Names:** every villager gets a persistent name, unique among nearby villagers. Names come from a pool by biome: `names.json`, `names_arid.json` (desert, badlands, savanna) and `names_tropical.json` (jungle, swamp, mangrove, beach). Each file is a JSON array of strings; add a culture with a new file and a case in `NameGenerator.culture`.
- **Own bed:** each villager claims a bed and keeps it; vanilla no longer swaps it. The claim is released if the bed is destroyed or the villager dies.
- **Daily routine:** breakfast and dinner are eaten visibly, and villagers chat in the evening around the bell.
- **Visible work:** farmers, librarians, cartographers, smiths, masons, butchers, fletchers, shepherds, fishermen, leatherworkers and clerics hold the tool of their trade and show particles and sounds at their job site. Farmers carry surplus crops to the nearest barrel or chest.
- **Rest day:** the last day of each calendar week villagers skip work and gather instead.
- **Old age:** with `lifespanDays` above 0, a village's oldest adult dies of old age after that many days (one per day, never below 2 adults left). Off by default.
- **Languages:** block names in en, pt-PT, pt-BR, es, fr, de.

### Village
- **Village names:** every village has a name; players see "Welcome to <name>" when they enter.
- **Calendar:** day, week, month and year from world time. `/villagers date` shows it.
- **Growth:** a village with a spare bed and enough food in stock gains a baby every `growthDays` days (about 1.7 real hours at the default 5).
- **Starvation:** a village with a Town Hall board and no food for `starveDays` days in a row loses its longest-lived adult (never the last one).
- **Catch-up:** days a village spent unloaded add the farmers' output to its stock when it loads again (at most 10 days).
- **Reputation and prices:** donating raises reputation (1 per 8 items). Reputation gives trade discounts up to 25%; food trades cost more while the village is short of food.

### Town Hall board
A thin 3x2 wooden panel on two legs. Craft it (8 oak planks around paper), place it facing you in a village (it needs room for six blocks) and right-click any part. Screen layout and what it accepts: [docs/town-hall-board.md](docs/town-hall-board.md).

- **Left (parchment):** six village facts: villagers and children, beds (missing or spare), food and days it lasts, reputation and price change, the calendar date (or rest day) and the project under way. The last line cycles every 5 seconds through more facts: the build queue in priority order, villagers per profession, comfort (beds for the villagers), paths near the board, surplus above demand, wealth (items in stock) and security (golems minus unrepaired damage).
- **Right:** the items the village needs most (food first, then what a build under way waits for, then hut materials when beds are short) with amounts, and one slot below to donate. Only needed items, and only the needed amount, are accepted (the surplus stays in the slot and returns to you on close); they are donated at once. Shift-click an inventory item to donate it too (also `/villagers donate`).
- A chest next to any part of the board is the village storage. Needs and growth read that stock.

### Location markers
Place a Market, Park, Tavern or Town Square Marker block (shapeless recipes: planks + emerald, sapling, bread or stone) to mark a 13x13 area; breaking the block removes it. While the village socialises, villagers go to one of the marked locations (weighted choice, different each day) instead of the bell.

Without blocks: `/villagers location add <market|park|tavern|town_square> <from> <to>` and `/villagers location list`.

### Repair and construction
- **Repair:** blocks destroyed by explosions, fire, endermen or door-breaking mobs inside a village are logged and rebuilt, a few per day, one item each from the village stock (bed heads and door tops are free). Each rebuilt block shows green sparkles and its place sound.
- **Construction:** `/villagers build <blueprint>` (op) starts a building at your position. Built-in blueprints: `hut` and `farm_plot`.
  - Each day the villager closest to the site walks there during working hours and places up to `buildPerDay` blocks one by one (with `walkingBuilders` off, or if it cannot get there in time, the blocks appear at once). One item each from the stock, on a cobblestone foundation, with oak swapped for the local biome's wood.
  - Buildings face the nearest dirt path (or the village centre).
  - Biome variants: `hut_arid` (sandstone, in desert, badlands, savanna) and `hut_snowy` (spruce, in snowy biomes). A datapack can add `<name>_arid` or `<name>_snowy` for any blueprint.
  - With `autoBuild`, a village short of beds that has a board and the stock starts a hut by itself; on a food shortage it builds farm plots, up to one per 4 villagers.
  - Datapacks add blueprints under `data/<namespace>/blueprints/`. Format, variants and oak swap: [docs/blueprints.md](docs/blueprints.md).
  - Where a site goes (ground, slope, levelling, obstacles): [docs/building-sites.md](docs/building-sites.md).
  - Build order, limits, obsolete huts and demolition: [docs/projects.md](docs/projects.md). Renovation of vanilla houses: [docs/renovation.md](docs/renovation.md).

## Configuration

NeoForge: `villagers_overhaul-common.toml`. Fabric: `config/villagers_overhaul.properties` (same names, created with defaults on first run).

| Option | Default | Effect |
|---|---|---|
| `workTasks` | `true` | Visible work tasks |
| `routineTasks` | `true` | Breakfast, dinner and evening chat |
| `announceVillage` | `true` | Village name title on entering |
| `catchUp` | `true` | Add farm output for days the village was unloaded |
| `repairPerDay` | `32` | Blocks of damage rebuilt per day from stock (0 = off) |
| `restDays` | `true` | Last day of each week is a rest day |
| `starveDays` | `5` | Days without food before a village loses a villager (0 = off) |
| `buildPerDay` | `64` | Blocks placed per day on build sites (0 = off) |
| `walkingBuilders` | `true` | A villager walks to the site and builds block by block instead of blocks appearing at once |
| `autoBuild` | `true` | Villages start huts and farm plots by themselves, on flat ground 12-36 blocks from the centre |
| `lifespanDays` | `0` | Days an adult lives before dying of old age (0 = never) |
| `growthDays` | `5` | Days between new villagers (0 = off) |
| `maxSites` | `1` | Auto-started build sites at once per village |
| `obsoleteDays` | `7` | Days an unused hut takes to count as obsolete (0 = never) |
| `renovate` | `true` | Renovate run-down vanilla houses from stock |
| `levelTerrain` | `true` | Level slopes under new buildings instead of rejecting them |
| `workParticlePercent` | `100` | Percent of work particles shown (0-100) |
| `workDisabled` | `` | Professions without work effects (comma list) |
| `daysPerWeek` | `7` | Days in a calendar week |
| `daysPerMonth` | `28` | Days in a calendar month |
| `monthsPerYear` | `12` | Months in a calendar year |

## Commands

| Command | Who | Effect |
|---|---|---|
| `/villagers date` | all | Show the calendar date |
| `/villagers village` | all | Village name, population, beds and needs |
| `/villagers donate` | all | Donate the held stack to the village |
| `/villagers location list` | all | List marked gathering areas |
| `/villagers location add <type> <from> <to>` | op | Mark a gathering area |
| `/villagers build <blueprint>` | op | Start a building at your position |
| `/villagers build status` | op | Progress of the village's build sites |
| `/villagers build cancel` | op | Drops every build site of the village you stand in |

## Development

Requires **JDK 21** in `JAVA_HOME` (JDK 25 does not work with the wrapper's Gradle 8.10).

```
./gradlew build                          # compile everything and run the JUnit tests
./gradlew :neoforge:runGameTestServer    # GameTests (close any runServer first)
./gradlew :neoforge:runClient            # development client
./gradlew :neoforge:runServer            # development server
./gradlew :fabric:build                  # Fabric jar
```

Layout: `common/` (logic, mixins and data; vanilla code only), `neoforge/` and `fabric/` (registration, events, config). Content (blueprints, names, recipes) is JSON/datapack.

Docs: [ARCHITECTURE.md](ARCHITECTURE.md), [PRD.md](PRD.md), [docs/decisions.md](docs/decisions.md), [docs/open-decisions.md](docs/open-decisions.md), [docs/villager-ai-hooks.md](docs/villager-ai-hooks.md) (how vanilla villager AI is hooked).

Reference: [docs/blueprints.md](docs/blueprints.md) (datapack building format), [docs/building-sites.md](docs/building-sites.md) (site search), [docs/projects.md](docs/projects.md) (project order and limits), [docs/renovation.md](docs/renovation.md) (house renovation), [docs/town-hall-board.md](docs/town-hall-board.md) (board screen).

## Fabric

`./gradlew :fabric:build` makes `fabric/build/libs/villagers_overhaul-fabric-*.jar` (needs Fabric API). Known gaps against NeoForge: wither and dragon block breaking is not logged for repair, and there are no GameTests. The build starts and its fire mixin applies; the other mixins and gameplay have not been run yet.

## License

[MIT](LICENSE). The project layout is based on the [MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) (CC0).
