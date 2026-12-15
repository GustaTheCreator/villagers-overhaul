# Blueprints

A blueprint is a building written as text: a palette that maps characters to block states, and layers of rows that place those characters. The mod reads every blueprint from datapacks, so you add a building without code.

Reference for the JSON format, file names and biome variants. For the placement rules see [building-sites.md](building-sites.md).

**Prerequisites:** you know JSON and Minecraft block state strings (for example `minecraft:oak_door[half=lower,facing=south]`). The mod ships `hut` and `farm_plot` plus biome variants; see the source in `common/src/main/resources/data/villagers_overhaul/blueprints/`.

## File location and name

- Path: `data/<namespace>/blueprints/<name>.json`.
- The blueprint name is the file name without `.json`. `blueprints/hut_arid.json` gives the name `hut_arid`.
- The namespace is not part of the name. Two datapacks with the same file name clash: the loaded map keys blueprints by name only, so one replaces the other.
- Blueprints reload with the datapacks (`/reload`).
- A file that fails to parse is skipped and logged as `Bad blueprint <id>`. The other blueprints still load.

## Fields

| Field | Type | Meaning |
|---|---|---|
| `palette` | object | Maps one character to one block state string. Each key must be exactly one character. |
| `layers` | array | Layers of the building, bottom first. Each layer is an array of row strings. |

A file without `palette` or `layers` fails to parse.

### Palette

- Each value is a block state string: a block id, with optional `[property=value,...]`.
- `minecraft:air` clears the block at that position.
- A character with no palette entry leaves the world untouched. The mod makes no step for it. The shipped files use `.` for this.
- A palette key longer than one character fails the whole blueprint.

### Layers

- Layer 0 is the bottom. Layer 0 sits on the ground surface where the site starts.
- Within a layer, the first row is north. Each row goes from west to east.
- `x` grows from west to east (the character index). `z` grows from north to south (the row index). `y` is the layer index.
- Rows may differ in length. The width is the longest row, the depth is the number of rows, and the height is the number of layers.

Example: a 3 by 3 floor with one lantern above its centre:

```json
{
  "palette": {
    "P": "minecraft:oak_planks",
    "L": "minecraft:lantern[hanging=false]",
    ".": "minecraft:air"
  },
  "layers": [
    ["PPP", "PPP", "PPP"],
    ["...", ".L.", "..."]
  ]
}
```

Save it as `data/<namespace>/blueprints/lantern_floor.json`. The name is `lantern_floor`.

## Build order and cost

- The mod places blocks in step order: layer by layer, then row by row, then character by character. Each non-air character is one step.
- Layer 0 blocks (the floor) get a cobblestone foundation underneath, and plants and loose natural ground in the column above them are cleared.
- Cost: each step costs one item of its block id, with the state removed. Air is free. Two kinds of step are free: the upper half of a door (`half=upper`) and the head of a bed (`part=head`). A bed foot counts once, as its bed id.
- A block state that does not parse places air and logs nothing. A typo in an id also makes the cost unpayable: the village never has the item, so the site waits.

## Oak swap

Any state that starts with `minecraft:oak_` takes the wood of the biome at the site. Only the `oak` prefix is swapped. Other woods, stone and glass stay as written.

| Biome path contains | Wood |
|---|---|
| `cherry` | cherry |
| `desert`, `badlands`, `savanna` | acacia |
| `taiga`, `snowy`, `frozen`, or exactly `grove` | spruce |
| `jungle` | jungle |
| `birch` | birch |
| `mangrove`, `swamp` | mangrove |
| anything else | oak (no swap) |

The biome is the biome path (for example `desert`), not the namespace. Use `oak` in your blueprint for anything that should follow the biome.

## Biome variants

A blueprint can have a variant for a biome. The name gets a suffix, and the variant is used when it exists. Otherwise the plain blueprint is used.

| Biome path contains | Suffix |
|---|---|
| `cherry` | `_cherry` |
| `badlands` | `_badlands` |
| `desert`, `savanna` | `_arid` |
| `snowy`, `frozen`, exactly `grove`, or `ice` | `_snowy` |
| `jungle`, `bamboo` | `_jungle` |
| `mangrove`, `swamp` | `_swamp` |
| anything else | none (plain name) |

The rules are checked in this order: cherry, badlands, arid, snowy, jungle, swamp. `cherry_grove` is cherry, not snowy.

Variant selection happens only in automatic building (`autoBuild`). The biome is read at the centre of the footprint. Example: in a desert, `hut` becomes `hut_arid` when that file exists. `farm_plot` becomes `farm_plot_arid` in a desert, and in a badlands it falls back to `farm_plot` because no `farm_plot_badlands` exists.

The manual command `/villagers build <blueprint>` (op) uses the name you type. It does not look for a variant.

Shipped variants:

| Plain name | Variants |
|---|---|
| `hut` | `hut_arid`, `hut_badlands`, `hut_cherry`, `hut_jungle`, `hut_snowy`, `hut_swamp` |
| `farm_plot` | `farm_plot_arid`, `farm_plot_snowy` |

A variant name that begins with `hut_` ranks as a bed building, and one that begins with `farm_plot_` ranks as a food building. See [projects.md](projects.md).

## Checks

- The mod does not check the blueprint against the world. Placement checks run when a site is chosen; see [building-sites.md](building-sites.md).
- A site whose blueprint is no longer loaded (removed datapack, reload without it) is dropped from its village on the next build tick. It does not count as built.

## Related

- [building-sites.md](building-sites.md): how a site is placed.
- [projects.md](projects.md): build order and limits.
- Source: `common/src/main/java/io/github/gustathecreator/villagersoverhaul/building/Blueprint.java`, `Blueprints.java`, `BiomeStyle.java`.
