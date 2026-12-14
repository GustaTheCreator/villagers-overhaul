# Architecture
## Overview
Multi-loader (NeoForge + Fabric). All logic lives in `common`, with no loader imports, and talks to Minecraft through thin interfaces (`Platform`, `VillagerAccess`, `WorldAccess`). Each loader only registers entities, events, config, networking and data.
## Components and responsibilities
- Identity: name, family, age, traits (NBT/attachment; names in datapack).
- Village: persistent logical entity (`SavedData`): houses, beds, workstations, population, stocks, prosperity.
- Ownership: house/bed/workstation assignment; replaces vanilla POIs for sleeping and working.
- Schedule: hourly blocks per profession and trait; visible tasks.
- Calendar: day → week → month → year in MC days; fires events.
- Needs: consumption/production per inhabitant.
- Autonomous blueprints: chooses blueprint and terrain, builds in phases spending stock.
- Relationships/memory and dialogue.
- Economy: trades by reputation and stock.
## Data model / storage
Village state in `SavedData`; villager state in NBT/attachment; content in JSON/datapack. TODO: schemas.
## Key flows
TODO: schedule cycle, catch-up on load, construction cycle.
## External services / integrations
None. Compatibility with vanilla villager AI via mixins/events.
## Constraints and trade-offs
See `docs/decisions.md`. Reduced simulation (LOD) far from the player.
## Directory layout
`common/` (logic + mixins, vanilla only via ModDevGradle), `neoforge/` (registration) — multi-project Gradle, based on MultiLoader-Template 1.21.1. `fabric/` comes after the MVP.
