# Villagers Overhaul

A Minecraft 1.21.1 mod (NeoForge, and a Fabric build that has only been boot-checked) that gives villagers a life, inspired by Skyrim and Red Dead Redemption 2.

## What it does (MVP)

- **Work tasks:** farmers, librarians, cartographers, smiths, masons, butchers, fletchers, shepherds, fishermen, leatherworkers and clerics hold their tool and show a work effect at their job site.
- **Names:** every villager gets a persistent name, unique among nearby villagers (a duplicate is renamed).
- **Village names:** every village gets a name; players see a "Welcome to <name>" title when they enter.
- **Town Hall board:** craft it (8 oak planks around paper), place it in a village and right-click: post-its show the village facts and needs, plus the stock; builds under way show their progress and the item they wait for. A chest on its side is the village storage; shift-click an inventory item on the board to donate it. Needs and growth read that stock.
- **Reputation and prices:** donating (board or `/villagers donate`) raises the village's reputation (1 per 8 items); reputation gives trade discounts up to 25%, and food trades cost more while the village is short of food.
- **Catch-up:** days a village spent unloaded add the farmers' output to its stock when it loads again (max 10 days).
- **Repair:** blocks destroyed by explosions, fire or mob griefing inside a village are logged and rebuilt a few per day, one item each from the village stock.
- **Rest day:** the last day of each calendar week, villagers skip work and spend the day idling and gathering.
- **Names:** villagers get names from a pool by biome (`names.json`, `names_arid.json` in desert/badlands/savanna, `names_tropical.json` in jungle/swamp/mangrove/beach); each file is a JSON array of strings, add a culture by adding a file and a case in `NameGenerator.culture`.
- **Old age:** with `lifespanDays` above 0, a village's oldest adult dies of old age once seen that many days (one per day, never below 2 adults left). Off by default.
- **Languages:** block names in en, pt-PT, pt-BR, es, fr, de.
- **Starvation:** a village with a Town Hall board and no food for `starveDays` days in a row loses its longest-lived adult (never the last one).
- **Location markers:** place a Market, Park, Tavern or Town Square Marker block (shapeless: planks + emerald / sapling / bread / stone) to mark a 13x13 area around it; breaking it removes the area. Villagers gather at marked locations while socialising.
- **Construction:** `/villagers build <blueprint>` (op) starts a building at your position (`hut`, `farm_plot`; datapacks can add more under `data/<ns>/blueprints/`). With `autoBuild`, a village short of beds that has a board and the stock for a hut starts one itself; on a food shortage it builds `farm_plot`s up to one per 4 villagers. New buildings face the nearest dirt path (or the village centre); in deserts, badlands and savannas the hut is sandstone (`hut_arid`), in snowy biomes spruce (`hut_snowy`) — a datapack can add `<name>_arid` or `<name>_snowy` for any blueprint. Villagers place `buildPerDay` blocks a day, one item each from the village stock, with a cobblestone foundation and oak swapped for the local biome's wood.
- **Growth:** a village with a spare bed and enough food in its stock gains a baby villager every `growthDays` days (about 1.7 real hours at the default 5).
- **Calendar:** day, week, month and year from world time; `/villagers date` shows it.
- **Marked locations:** `/villagers location add <market|park|tavern|town_square> <from> <to>` marks a box; while the village socialises, villagers go to one of them (weighted choice, different each day) instead of the bell. `/villagers location list` shows them.
- **Daily routine:** villagers visibly eat breakfast and dinner and chat in the evening around the bell.
- **Own bed:** every villager claims a bed and keeps it; vanilla no longer swaps it. If the bed is destroyed or the villager dies, the claim is released.
- **Visible work:** farmers, librarians and smiths (armorer, weaponsmith, toolsmith) hold the tool of their trade and show particles and sounds at their workstation. Farmers carry surplus crops to the nearest barrel or chest.

Out of scope for the MVP: calendar, village needs, autonomous building, reputation-based trading (see `PRD.md`).

## Configuration

File `villagers_overhaul-common.toml`:

| Option | Default | Effect |
|---|---|---|
| `workTasks` | `true` | Enables or disables the visible work tasks |
| `routineTasks` | `true` | Villagers eat bread at breakfast and dinner and chat while the village socialises |
| `announceVillage` | `true` | Shows the village name as a title when a player enters a village |
| `catchUp` | `true` | Add farm output to the village stock for days the village was unloaded |
| `repairPerDay` | `32` | Blocks of explosion damage a village rebuilds per day from its stock (0 = off) |
| `restDays` | `true` | The last day of each calendar week is a rest day: no work, villagers gather instead |
| `starveDays` | `5` | Days in a row without food before a village with a Town Hall board loses a villager (0 = off) |
| `buildPerDay` | `64` | Blocks a village places per day on its build sites, paid from its stock (0 = off) |
| `lifespanDays` | `0` | Days an adult villager lives before dying of old age (0 = never) |
| `autoBuild` | `true` | A village short of beds with a board and enough stock starts a hut by itself on flat ground 12-36 blocks from its centre |
| `growthDays` | `5` | Minecraft days between new villagers in a village with a spare bed and enough food (0 = off) |
| `daysPerWeek` | `7` | Minecraft days in a calendar week |
| `daysPerMonth` | `28` | Minecraft days in a calendar month |
| `monthsPerYear` | `12` | Months in a calendar year |

## Development

Requires **JDK 21** in `JAVA_HOME` (JDK 25 does not work with the wrapper's Gradle 8.10).

```
./gradlew build                          # compile and run the JUnit tests
./gradlew :neoforge:runGameTestServer    # GameTests (bed assignment, work tasks)
./gradlew :neoforge:runClient            # development client
./gradlew :neoforge:runServer            # development server
```

Layout: `common/` (logic and mixins, vanilla code only) and `neoforge/` (registration, config, GameTests). See `ARCHITECTURE.md` for details, `docs/mvp-plan.md` for the plan and `docs/villager-ai-hooks.md` for how vanilla villager AI is hooked.

## Status

Early development: the MVP above works on NeoForge for Minecraft 1.21.1 and is covered by JUnit tests and GameTests, but it has not had much play-testing yet. Expect rough edges. Issues and ideas are welcome.

## License

[MIT](LICENSE). The project layout is based on the [MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) (CC0).

## Fabric

`./gradlew :fabric:build` makes `fabric/build/libs/villagers_overhaul-fabric-*.jar` (needs Fabric API). Settings live in `config/villagers_overhaul.properties` (same names as the table above, created with defaults on first run). Known gaps against NeoForge: wither and dragon block breaking is not logged for repair, and there are no GameTests. The Fabric build starts and its fire mixin applies, but gameplay has not been run on it yet.
