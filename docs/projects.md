# Projects

How a village orders and limits its building projects, when old huts count as obsolete, and what demolition gives back.

A project is a build site: a building under way, with its blueprint, origin and progress. See [blueprints.md](blueprints.md) for the blueprint and [building-sites.md](building-sites.md) for where a site goes.

**Prerequisites:** a village with a Town Hall board and stock for the building. Settings are in the README configuration table.

## Daily order

Once per Minecraft day, each village runs these steps in order:

1. Catch-up for days it was unloaded.
2. Population growth.
3. Repair: rebuilds logged damage, from the repair budget (`repairPerDay`).
4. Renovation of run-down houses (see [renovation.md](renovation.md)).
5. Automatic start of a new site (`autoBuild`, limited by `maxSites`).
6. Builders: the day's block budget (`buildPerDay`), spent in priority order. With `walkingBuilders` on, one villager walks to the first project and places the blocks during working hours.
7. Obsolete check of finished huts.
8. Starvation and ageing.

Repair always runs before any project block is placed that day. Damage in the village is rebuilt first, then projects take the rest of the budget and the stock.

## Priority order

Projects are sorted by rank. A lower rank goes first. The rank depends on the blueprint and on what the village lacks right now.

| Blueprint kind | Beds short | Beds fine |
|---|---|---|
| Bed house (`hut`, `hut_*`) | 0 | 3 (last) |
| Farm plot (`farm_plot`, `farm_plot_*`) | food short: 1; food fine: 3 | food short: 0; food fine: 3 (last) |
| Anything else | 2 | 1 |

Read the table as: beds first, then food, then other projects. With beds short and food short, a bed house is 0, a farm plot is 1, and anything else is 2. With beds fine and food short, a farm plot is first.

- "Beds short" means the village has fewer spare beds than villagers. "Food short" means its stock is below 4 food per villager.
- Ties keep the order in which the sites were started.
- A bed house or farm plot that nobody needs goes last.
- The order applies when builders pick the day's project. It is computed fresh each day, not stored.

## Limits on automatic start

`maxSites` (default `1`) limits how many sites a village starts by itself. It counts sites under way, not finished buildings. Values below 1 act as 1.

Manual starts with `/villagers build <blueprint>` ignore `maxSites`. An op can start more sites than the limit.

## Obsolete huts

A finished hut becomes obsolete when no villager has claimed a bed inside it for `obsoleteDays` days in a row (default `7`, `0` = never).

- Each day, a finished hut's empty-day counter goes up by one when none of its claimed beds lies inside the hut's footprint. It resets to zero when one does.
- The footprint is the square of the hut's larger side, from its origin. A bed counts when it is within 8 blocks of the origin's height.
- An obsolete hut is only reported. `/villagers build status` lists it as `(obsolete: empty N days)`. The mod never removes a hut by itself.

## Demolition

`/villagers demolish` (op) takes down the nearest building of the village to the sender. That building can be under way or finished.

- Each block the site placed is removed if it is still there and is still the same block type.
- Only the blocks that were paid for go back to the village stock, one item each. Free steps (bed heads, upper door halves) are removed but not refunded.
- Foundation cobblestone is neither removed nor refunded.
- The site is then forgotten. A finished building no longer counts as built.
- The reply reports how many items went back to the stock.

Demolish gives back only what the building paid for and still has. Blocks that were broken or replaced by players or mobs are not refunded.

## Related

- [blueprints.md](blueprints.md): blueprint format, variants, costs.
- [building-sites.md](building-sites.md): site search and levelling.
- [renovation.md](renovation.md): fills missing walls and roofs of vanilla houses.
- Source: `common/src/main/java/io/github/gustathecreator/villagersoverhaul/building/Priority.java`, `AutoBuild.java`, `Obsolete.java`, `Demolition.java`, `village/VillageDaily.java`.
