---
name: villagers-board-assets
description: "Regenerate or change the Town Hall board art: block parts, item model and GUI texture. Use for \"board model\", \"board texture\", \"buggy sides\", \"board GUI layout\", \"z-fighting\", \"gen_board\". Not for other content (villagers-content) or the menu logic (feature)."
---

Never edit the generated JSON/PNG by hand; edit the script and regenerate from the repo root.

1. **Models**: `python tools/gen_board_models.py` writes `models/block/town_hall_board_x{0..2}_y{0..1}.json` and `models/item/town_hall_board.json` (6 parts, front faces north, px 0 is the +x side). Rules that fixed the glitches: skip faces shared with a neighbouring part (coplanar faces z-fight), `"ambientocclusion": false` on thin parts, faces without `uv`, display `scale` and `rotation` as arrays.
2. **GUI texture**: `python tools/gen_board_gui.py <out.png>` → `textures/gui/town_hall_board.png`, size 256x256 (image art 256x190). `BoardScreen` blits with the real texture size (256, 256); a PNG of another size stretches the GUI.
3. **Layout constants** live in `BoardMenu` (slot positions `needX/needY`, `DONATE_X/Y`, inventory at 48,108 and hotbar 48,166) and `BoardScreen` (title 15,14; stats scale 0.68, line 12). Change slots and texture together.
4. **Check**: `./gradlew build`, then look in game (sides, back, item in hand, GUI edges) with `villagers-client-test`; final art from the user replaces provisional textures (issues #1, #2).

Handoff: look in game → `villagers-client-test`; polish of the screen layout → `frontend`; new lang keys → `villagers-content`.
