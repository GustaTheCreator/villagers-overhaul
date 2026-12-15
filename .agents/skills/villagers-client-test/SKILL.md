---
name: villagers-client-test
description: "Run villagers-overhaul in a real client for visual and gameplay checks: the Prism instance and the Docker harness, both driven through ai-mine. Use for \"test in Prism\", \"launch the test world\", \"go to the village\", \"screenshot the board\", \"update the mod jar\". Not for headless tests (villagers-gametest)."
---

Process, edge cases and clean-up rules: personal skill `mod-testing`. Project specifics:

1. **Build the jar**: `./gradlew :neoforge:build` → `neoforge/build/libs/villagers_overhaul-neoforge-1.21.1-0.1.0.jar`.
2. **Prism** (instance `villagers-neoforge`, MC 1.21.1 + NeoForge 21.1.268, mods in `%APPDATA%\PrismLauncher\instances\villagers-neoforge\minecraft\mods\`): if `javaw.exe` runs, tell the user and close it; delete the old `villagers_overhaul*.jar`, copy the new one. The ai-mine jar `mcpfabric-neoforge-1.1.0+1.21.1.jar` stays in that folder.
3. **World**: save `Seed Plains` (seed `26667923536`, creative, commands on, spawn `25,70,25`, plains village at x 25, y 68, z 25; `/tp @s 25 70 25`). Launch: `prismlauncher.exe --launch villagers-neoforge --world "Seed Plains"` (full path in `docs/testing.md`). Log: `...\minecraft\logs\latest.log`.
4. **Drive it only through ai-mine** (HTTP `/rpc`, `command.run`, `ui.click`, `screen.get`; config `minecraft/config/mcpfabric.config.json`). Never SendKeys or the user's mouse/keyboard.
5. **Docker**: harness `mc-docker-test-env`, seed folder with the mod jar + ai-mine; fresh world → `forceload add -64 -64 64 64`, `place structure minecraft:village_plains 0 70 0`, `spreadplayers`, `execute as @a at @s run setblock ~ ~ ~3 villagers_overhaul:town_hall_board` (places one part only; use the item for the full board). Remove container and image afterwards.
6. **Scenarios worth a screenshot**: board sides and GUI (inventory, text, needs), donation (needed amount only, board item refused), builders walking and placing, broken house rebuilt from stock, meal sound not constant. Delete every screenshot after the test.

Handoff: failures → `debug`, then `fix`; settled results → `docs/decisions.md`; headless cases → `villagers-gametest`.
