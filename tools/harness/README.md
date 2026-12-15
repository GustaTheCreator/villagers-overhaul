# Real-client test harness (Villagers Overhaul)

Local only (not in CI: slow, heavy download, needs a login). Copied from the standalone mc-docker-test-env; the Microsoft login, when needed, stays in the Docker volume `hmc-data` outside this repo and is never committed.

Villagers Overhaul: `sh get-ai-mine.sh neoforge 1.21.1 villagers`, copy `neoforge/build/libs/*.jar` to `s/villagers/mods/`, then `sh up.sh vo villagers` as below.


Run a real Minecraft client in Docker (Xvfb + [HeadlessMC](https://github.com/headlesshq/headlessmc)), drive it over the [ai-mine](https://github.com/GustaTheCreator/ai-mine) bridge mod (also an MCP server), run commands, and grab a screenshot. Opens no window on Windows. Works with any loader and version HeadlessMC can launch (fabric, neoforge, forge, ...); the automated world creation needs the ai-mine bridge (see Coverage).

Tested: Fabric, NeoForge and Forge on Minecraft 1.21.1, and a Fabric dedicated server.

## Requirements
Docker Desktop and Git Bash. A local [ai-mine](https://github.com/GustaTheCreator/ai-mine) checkout next to this repo (or set `AI_MINE=<path>`) and JDK 21 to build it (26.x nodes: JDK 25); ai-mine has no releases yet. Rendering: Windows + WSL2 + NVIDIA GPU by default (D3D12 passthrough). On any other host use `GPU=none` (software rendering, slow). Run `export MSYS_NO_PATHCONV=1` first in Git Bash.

## Setup (once per loader + version)
```bash
sh setup.sh <loader> <mc-version>          # builds image mc-test, downloads the game, no login
LOGIN=1 sh setup.sh <loader> <mc-version>  # first time only: Microsoft login, token kept in volume hmc-data
JAVA=17 sh setup.sh forge 1.20.1           # older Minecraft: JAVA=17 (1.18-1.20.4) or 8 (up to 1.16); image mc-test:j17
```
Minecraft 26.x needs Java 25 (`JAVA=25`, not tested).

## Per test
```bash
sh get-ai-mine.sh <fabric|neoforge|forge> <mc-version> <seed>   # ai-mine bridge (+ Fabric API on Fabric) into s/<seed>/mods/, builds it if missing
# copy the mod(s) under test into s/<seed>/mods/
sh up.sh <name> <seed>                                       # IMG=mc-test:j17, GPU=none, CAPS="--cpus 8 --memory 6g"
docker exec <name> python3 -I /tmp/run.py <loader> <mc-version> 2G "recipe give @a some:recipe"
docker cp <name>:/tmp/world.png ./world.png
docker rm -fv <name>
docker rmi mc-test                                           # when done; then `docker desktop stop` if nothing else runs
```
A seed is a folder in `s/` (`mods/`, `config/`, `shaderpacks/`), copied over `s/base/` into a throwaway game dir. Tests share only the login volume. `run.py` starts the game, creates a world over the ai-mine bridge, runs your commands, waits 45 s, takes `/tmp/world.png` and prints peak memory.

### Dedicated server + client (Fabric)
```bash
docker exec <name> python3 -I /tmp/server.py <mc-version> 2G "<log line to wait for>" 180
```
Starts a flat offline server in `/srv` (mods from the seed) and the client, waits for the line in either log, saves `/tmp/server-world.png`, prints matching lines. Your test mod must connect the client itself (e.g. `ConnectScreen.connect` on the title screen).

## Coverage
- ai-mine covers Fabric and NeoForge for each folder in `ai-mine/versions/` (1.21.1-1.21.11 and 26.1-26.3; no NeoForge node for 1.21.2), and Forge 1.21.1. Nothing exists for other Forge versions or for versions before 1.21.1: there the game launches but `run.py` cannot drive the UI; use `xdotool` (1600x900: Singleplayer 800,398; Create New World 564,851). See the open issues.
- `run.py` clicks widgets by their 1.21.1 text (`Game Mode: Survival`, `Create New World`); other versions may differ.

## Notes
- Default caps `--cpus 6 --memory 4g`, `maxFps:30`: light test, two can run in parallel. Modpack or Sodium/Voxy/shaders: heavy, run alone, e.g. `CAPS="--cpus 8 --memory 6g" sh up.sh <name> render` and `-Xmx3G`. Never run two uncapped containers.
- `command.run` runs without a player: use `@a`, not `@s`.
- Voxy far LODs render patchy in Docker (undiagnosed): don't validate LODs here.
- Shaders: `config/iris.properties` with `shaderPack=<file>.zip`, `enableShaders=true`.
- Logs and screenshots may contain the account name: review before sharing.
- The Microsoft token lives only in `hmc-data`. Never copy or commit it. Delete with `docker volume rm hmc-data`.

## License
MIT
