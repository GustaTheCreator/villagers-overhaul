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
2. Each villager claims a house and a bed and only sleeps there.
3. Villagers with a profession work at their profession's workstation and do visible tasks.
4. Daily routine by schedule (wake up, eat, work, socialise, dinner, sleep).
5. Calendar day/week/month/year in MC days, configurable.
6. The village builds houses and fields from blueprints, according to needs.
7. Existing vanilla villages are adopted.
8. Trades by reputation and stock.
9. Player reputation and memory; rumours; contextual dialogue.
10. Birth and death configurable.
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
