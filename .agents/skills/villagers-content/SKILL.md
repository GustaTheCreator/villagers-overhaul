---
name: villagers-content
description: "Add or change villagers-overhaul content that lives in JSON/datapack: blueprints and biome variants, name pools, recipes, loot tables and lang keys. Use for \"add a blueprint\", \"new hut variant\", \"more names\", \"translate a string\", \"new recipe\". Not for Java logic (backend/feature) or board art (villagers-board-assets)."
---

Rule: content stays in JSON, no Java for content. Files under `common/src/main/resources/`.

1. **Blueprint** `data/villagers_overhaul/blueprints/<name>.json`: `palette` (char → block state, `.` = air) and `layers` (bottom to top, rows of equal width). Write oak materials only; `BiomeStyle` swaps the wood by biome. Door/bed need both halves (`half=lower/upper`, `part=foot/head`).
2. **Biome variant**: file `<name>_arid.json` (desert, badlands, savanna) or `<name>_snowy.json` (snowy, frozen, grove, ice); plain file is the fallback. Variants keep the same palette keys so material costs match.
3. **Names** `data/villagers_overhaul/names.json`, `names_arid.json`, `names_tropical.json`: keep the existing structure, no duplicates; duplicates are resolved at runtime but keep pools clean.
4. **Lang** `assets/villagers_overhaul/lang/` has six files (en_us, pt_pt, pt_br, es_es, fr_fr, de_de): every new key goes in all six; pt-PT, not pt-BR, in `pt_pt`.
5. **Recipes** in `data/villagers_overhaul/recipe/`.
6. **Check**: `./gradlew build`, then a GameTest that builds the new blueprint from stock (model: `villageBuildsHutFromStock`); a JSON typo only shows at load time.

Handoff: tests → `villagers-gametest`; look in game → `villagers-client-test`; README/docs table of content → `docs`; Java logic → `feature`.
