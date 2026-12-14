# PRD — Villagers Overhaul
## Problem
Vanilla villagers sleep in any bed, do not live near their workplace, only wander without purpose, have no names, and the village never changes.
## Users
Minecraft players (NeoForge/Fabric) who want living villages in the style of Skyrim/RDR2. First user: the author.
## Goals / Non-goals
Goals: villagers as NPCs with identity, own house/bed, daily routine, calendar and a village that grows.
MVP non-goals: calendar and events, village needs, autonomous construction, relationships/rumours, trade economy, birth/death, Fabric (comes later).
## Requirements
1. Each villager has a name, family, age and traits.
2. Each villager claims a house and a bed and only sleeps there; the house is a home location and the bed is found inside it.
3. Villagers with a profession work at their profession's workstation and do visible tasks.
4. Daily routine by schedule (wake up, eat, work, socialise, dinner, sleep).
5. Calendar day/week/month/year in MC days, configurable.
6. The village builds houses and fields from blueprints, according to needs.
7. Existing vanilla villages are adopted.
8. Trades by reputation and stock.
9. Player reputation and memory; rumours; contextual dialogue.
10. Birth and death configurable.
11. Shared village state: population, housing, stock, wealth, comfort and security are stored per village (not per villager) and persist.
12. Village needs: the village computes what it lacks and what it has in surplus from that state.
13. Trade Board: one in-world screen showing needs, surplus, projects and workforce; the player trades with or donates to the village stock there.
14. Staged construction: builds from datapack blueprints appear as real in-world projects (preview, missing-material list); the player can bring materials and help finish them.
15. Unloaded villages keep simulating with abstract catch-up rules (no pathfinding), so calendar, needs and construction progress while away.
16. The player influences the village through infrastructure and materials, never by micromanaging villagers.
17. Custom areas: the player can define a location (house, workplace, market, park, tavern, town square) and villagers use it. Types are data-driven. Boundaries are free-form (not only rectangles) with allowed floors and heights; locations are shared by many villagers.
18. The daily routine includes visiting markets, parks, the tavern and the town square when the village has them. Destinations are weighted choices, so days differ; work days and rest days differ.
19. Construction is terrain-aware (placement adapts to slope and obstacles) and biome-aware (blueprint materials and style per biome).
20. Repair and recovery: damaged buildings are repaired and interrupted or failed construction resumes or is cleaned up.
## Acceptance criteria
MVP (requirements 1–4, NeoForge only, Minecraft 1.21.1, 3 professions: farmer, blacksmith, librarian):
- In an existing vanilla village, each villager receives a name and its own house and bed, and only sleeps there.
- Each villager of the 3 professions goes to their workstation in the morning, does their visible task and returns home at night:
  - farmer: plants, harvests and takes food to the granary;
  - blacksmith: works at the forge and hammers the anvil;
  - librarian: tidies books and reads at the bookshelf.
- Persists when saving and reloading the world.
- The project's automated tests pass. TODO: command.
## Milestones
See roadmap in `PersonalProjects/Minecraft/Villagers Overhaul` (Obsidian): foundation → house/bed → schedule → calendar → economy → blueprints → relationships → polish.
## Risks / assumptions
Unloaded chunks, performance, autonomous construction, compatibility with vanilla villager AI, version choice.
