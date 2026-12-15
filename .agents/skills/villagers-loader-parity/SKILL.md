---
name: villagers-loader-parity
description: "Add a feature to villagers-overhaul so it works on both NeoForge and Fabric: logic in common, thin registration per loader. Use for \"add a config option\", \"register a menu/block/command\", \"works on Fabric too\", \"loader parity\". Not for pure common logic (feature) or content (villagers-content)."
---

1. **Logic first** in `common` (vanilla imports only: no NeoForge/Fabric). A loader needs new code only to register: entities, blocks, menus, events, config, networking.
2. **Config option**: field in `Settings` (`public static volatile`), then `neoforge/.../ModConfig.java` and `fabric/.../FabricConfig.java`; add the row to the README config table.
3. **Block / menu**: NeoForge `ModBlocks` (DeferredRegister; `IMenuTypeExtension.create`), screens in `ClientSetup` (`RegisterMenuScreensEvent`, `@EventBusSubscriber(value = Dist.CLIENT)`); Fabric `VillagersOverhaulFabric` (`new MenuType<>(..., FeatureFlags.VANILLA_SET)`) and `VillagersOverhaulFabricClient` (`MenuScreens.register`, entrypoint `client` in `fabric.mod.json`). Shared holder in `common` (e.g. `BoardMenus.type`).
4. **Mixins** in `common` when both loaders can apply them; loader-specific ones under `<loader>/.../mixin`.
5. **Check both**: `./gradlew build` and `./gradlew :fabric:build`; `:fabric:runServer` for a start check (eula in `fabric/runs/server/eula.txt`, ignored). GameTests exist for NeoForge only: say so in the report.
6. **Record**: decision in `docs/decisions.md`; README if the user sees it.

Handoff: tests → `villagers-gametest`; client check → `villagers-client-test`; design questions → `arch-design`.
