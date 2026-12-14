# Villagers Overhaul

A Minecraft 1.21.1 mod (NeoForge; Fabric later) that gives villagers a life, inspired by Skyrim and Red Dead Redemption 2.

## What it does (MVP)

- **Names:** every villager gets a persistent name, unique among nearby villagers.
- **Own bed:** every villager claims a bed and keeps it; vanilla no longer swaps it. If the bed is destroyed or the villager dies, the claim is released.
- **Visible work:** farmers, librarians and smiths (armorer, weaponsmith, toolsmith) hold the tool of their trade and show particles and sounds at their workstation.

Out of scope for the MVP: calendar, village needs, autonomous building, reputation-based trading (see `PRD.md`, in Portuguese).

## Configuration

File `villagers_overhaul-common.toml`:

| Option | Default | Effect |
|---|---|---|
| `workTasks` | `true` | Enables or disables the visible work tasks |

## Development

Requires **JDK 21** in `JAVA_HOME` (JDK 25 does not work with the wrapper's Gradle 8.10).

```
./gradlew build                          # compile and run the JUnit tests
./gradlew :neoforge:runGameTestServer    # GameTests (bed assignment, work tasks)
./gradlew :neoforge:runClient            # development client
./gradlew :neoforge:runServer            # development server
```

Layout: `common/` (logic and mixins, vanilla code only) and `neoforge/` (registration, config, GameTests). See `ARCHITECTURE.md` for details, `docs/mvp-plan.md` for the plan and `docs/villager-ai-hooks.md` for how vanilla villager AI is hooked. Project docs are written in Portuguese; code and commits are in English.

## License

Undecided (all rights reserved for now).
