# Building sites

How a village picks the place for a new building, and what happens on the ground while it builds. Covers automatic building (`autoBuild`). The manual command places a building where you stand and skips the search.

**Prerequisites:** the blueprint format in [blueprints.md](blueprints.md). A village with a Town Hall board, since building starts from the board.

## Summary

1. The village picks the next blueprint: a bed house first, then a farm plot when food is short.
2. It tries 32 candidate corners, nearest ring first.
3. The first corner that passes the ground, flatness, roof and overlap checks gets the site.
4. If the stock lacks the materials for that building, nothing starts. The search does not try the next corner; it waits for the next day.

## Candidate corners

Corners lie on 4 rings around the village centre. The rings are 12, 20, 28 and 36 blocks out. Each ring has 8 corners: one per compass direction, in this order.

| Constant | Value | Meaning |
|---|---|---|
| `FIRST_RING` | 12 | Distance of the first ring |
| `RING_STEP` | 8 | Distance added per ring |
| `RINGS` | 4 | Number of rings (12 to 36 blocks) |

The candidate is the north-west corner of the footprint. The footprint is square: its side is the longer of the blueprint's width and depth.

## Ground checks

Each check runs on a candidate corner. A candidate fails on the first check it does not pass.

1. **Loaded chunks.** Every sampled column must be in a loaded chunk. Unloaded ground is never built on.
2. **Ground type.** The footprint is sampled at every second column (even offsets from the corner). Each sampled ground block must be natural and dry:
   - accepted: dirt, sand, stone, terracotta, gravel, clay, sandstone, red sandstone, snow block;
   - rejected: any fluid (water, lava) and ice. A water column fails here.
3. **Flatness.** Five surface heights are sampled: the four corners and the centre. The highest minus the lowest must be within the limit:
   - `levelTerrain` on: at most `MAX_LEVELLED` = 4 blocks;
   - `levelTerrain` off: at most `MAX_SLOPE` = 2 blocks.
4. **Roof and overhangs.** The footprint is sampled every 3 blocks. The candidate fails when a solid block stands more than 8 blocks above the lowest floor of the footprint (`MAX_BUILDING_HEIGHT`). Leaves do not count, because the height map ignores them.
5. **Overlap.** The footprint may not overlap a site under way of the same village. A one-block margin counts as overlap.

Finished buildings are not part of the overlap check. They only affect the result through the flatness and roof checks.

## Levelling

With `levelTerrain` on (the default), uneven ground is levelled while the site builds:

- Natural ground above a floor block is replaced by that floor block (cut).
- Under a floor block, air or water is filled with cobblestone down to 4 blocks. Each cobblestone is one item from the stock. Filling stops when the stock runs out.
- In the column above a floor block, up to 8 blocks of plants, leaves and natural ground are cleared.

With `levelTerrain` off, natural ground is an obstacle and the site stops at it.

## Obstacles

A step is blocked when the block already in its place is not clearable and not natural ground that may be cut. Clearable blocks: air, replaceable blocks (grass, flowers, snow layers) and leaves.

- A blocked step waits. The site status line names the blocker, for example `blocked by oak_log`.
- Logs, other buildings and, when `levelTerrain` is off, natural ground all block.

## Orientation

The front of a blueprint is its south side. The building turns so the front faces the nearest dirt path within 20 blocks of the site. With no path in range, it faces the village centre.

## Materials

After a candidate passes the checks, the materials for the building are compared with the village stock. If any item is short, the search returns nothing for that day. Construction resumes when the stock refills.

Each block placed takes one item from the stock, except the free steps listed in [blueprints.md](blueprints.md#build-order-and-cost).

## Limits

- Automatic building starts at most one site at a time, unless `maxSites` is higher. See [projects.md](projects.md).
- Each candidate corner lies 12 to 36 blocks from the village centre.
- Only the first corner that fits is used, so a poor first choice is not revisited.

## Related

- [blueprints.md](blueprints.md): what a blueprint contains.
- [projects.md](projects.md): which site builds first.
- Source: `common/src/main/java/io/github/gustathecreator/villagersoverhaul/building/AutoBuild.java`, `SiteFinder.java`, `Terrain.java`, `Construction.java`.
