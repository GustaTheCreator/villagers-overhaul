# Renovation

Renovation fills the missing walls and roof of a vanilla house that a village bed belongs to. Villagers pay for it with planks from the village stock.

It is separate from repair. Repair rebuilds blocks that the mod logged as destroyed. Renovation only adds blocks where a house has gaps, and never removes or changes a block that stands.

**Prerequisites:** a village with a Town Hall board and planks in its stock. Settings: `renovate` (default `true`) and `repairPerDay` (default `32`) in the README configuration table.

## What it does

Once per village per Minecraft day:

1. Finds the villagers' beds in the village: home points of interest within the village radius, sorted by position.
2. For each loaded bed, checks the house around it (below).
3. Places the missing blocks it finds, one plank each taken from the stock, until the day's budget runs out.

Renovation works on houses, not on new buildings. Beds that lie within 24 blocks (Manhattan distance) of a site under way are skipped, so renovation never fights a project.

## Budget

The daily budget is `max(8, repairPerDay / 2)` blocks per village. With the default `repairPerDay` of 32, that is 16 blocks a day. With `repairPerDay` at 0, the budget is still 8. Turn renovation off with `renovate = false`.

When the stock runs out of planks, renovation stops until the next day.

## Detecting a house

Probes start from the row two blocks above the bed's feet and go in four directions, up to 5 blocks each (`REACH`). A direction is walled when a block that blocks movement stands within that reach.

| Walls found | Result |
|---|---|
| Fewer than 3 | Not a house. Nothing is placed. |
| 3 | One wall is missing. Its position comes from the side walls (see below). |
| 4 | A house. Its walls and roof are checked. |

Other checks:

- The block under the bed must block movement. Without a floor, nothing is placed.
- A house whose two opposite walls are more than 9 blocks apart (sum of the two probe distances) is treated as a hall, not a house. Nothing is placed.
- The roof is the first solid block found in the bed's column, 3 to 8 blocks above the bed's feet. Without a roof, the mod fills the open top.
- The wall height runs up to the roof when there is one. Otherwise it is the tallest column beside the bed, between 2 and 6 blocks.

### Missing wall

With three walls, the open side is found by stepping out from the bed in the open direction, up to 5 blocks. The step stops where the two side walls stop reaching. The missing wall is placed at the last position where both side walls still reach.

### Missing roof

A missing roof fills the interior of the room at the top of the walls, where no block stands yet.

### Doorways

A wall that has one or two open blocks in its two lowest rows is treated as a doorway and left alone. A missing wall found by the three-wall rule is always filled. It gets no doorway exception.

### Size cap

When the total cells to fill exceed 120, the house is left alone. The mod never fills part of a house it cannot finish.

## Materials

Planks are the village's oak planks, with the oak swapped for the biome's wood (see [blueprints.md](blueprints.md#oak-swap)). Each placed block takes one plank from the village stock. A block the village cannot pay for is not placed, and renovation stops for the day.

## Limits

- Rectangular rooms only. L-shaped or irregular houses may be left partly open.
- Only air and replaceable blocks are filled. Existing blocks are not touched.
- A bed is only checked when its chunk is loaded.
- Renovation does not use the damage log that repair reads. Blocks it places are not rebuilt by repair.

## Related

- [projects.md](projects.md): daily order and how renovation sits among projects.
- Source: `common/src/main/java/io/github/gustathecreator/villagersoverhaul/village/Renovation.java` (pure rules, unit-tested) and `Renovate.java` (world step).
