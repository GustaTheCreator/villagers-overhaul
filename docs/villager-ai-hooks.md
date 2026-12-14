# Villager AI: pontos de injeção (spike, passo 2)

Fonte: leitura estática das fontes vanilla 1.21.1 (NeoForge). Não extraídos: `PoiManager`, `Brain`, `LivingEntity.startSleeping`; o que depende deles está marcado **a verificar em runtime**.

## Conclusões que mudam o plano

1. `AcquirePoi` de HOME só corre com HOME **ausente** (`VillagerGoalPackages:46`, `AcquirePoi:38`). Se atribuirmos HOME nós, o vanilla não reivindica outra cama. Para o caso normal o mixin de bloqueio (passo 6) é desnecessário.
2. O mesmo vale para JOB_SITE: `AcquirePoi` exige JOB_SITE e POTENTIAL_JOB_SITE ausentes (`:43`) e só para adultos.
3. O vanilla só desfaz HOME em 4 sítios (abaixo). Em vez de os bloquear, o nosso sistema deteta HOME ausente e reatribui.
4. Bebés recebem HOME por `VillagerMakeLove.giveBedToChild` (`:120-123`) sem `take` extra: tratar na reprodução (passo 6).

## Quando o vanilla limpa HOME / JOB_SITE

| Local | Condição | Efeito |
|---|---|---|
| `ValidateNearbyPoi` HOME, REST prio 3 (`VillagerGoalPackages:110`; `ValidateNearbyPoi:26-32`) | a <16 blocos; cama inexistente, ou ocupada por outro | erase HOME (+ release se ocupada) |
| `SetWalkTargetFromBlockMemory` HOME, REST (`:109`; `SetWalkTargetFromBlockMemory:39-53`) | dimensão diferente, inalcançável >1200 ticks, ou 1000 falhas | release + erase |
| `Villager.die` / `thunderHit` (`Villager:653-669`, `:836`) | morte | `releaseAllPois` (liberta tickets, não apaga memória) |
| `ValidateNearbyPoi` JOB_SITE, CORE (`:37`) | posto não corresponde à profissão | erase |
| `ResetProfession` (`:14-24`) | JOB_SITE ausente, xp 0, nível ≤1 | profissão NONE + `refreshBrain` |
| `PoiCompetitorScan.selectWinner` (`:52`) | dois aldeões disputam o posto | erase JOB_SITE do perdedor, sem release |

Caso jogador a dormir na cama do aldeão: `ValidateNearbyPoi` apaga HOME e liberta o ticket. Reatribuir outra cama.
Dois aldeões com o mesmo HOME: o segundo é apagado e o release liberta um ticket ainda em uso. Nunca atribuir a mesma cama a dois.

## Sono

`SleepInBed` (`:28-49`): exige HOME presente, cooldown 100 ticks, bloco em `BlockTags.BEDS`, não `OCCUPIED`, aldeão a <2.0 do centro. Não consulta o `PoiManager`; a ocupação vem do estado do bloco. `stop` aplica cooldown de 40 ticks.

## Schedule e atividades

- `Schedule.VILLAGER_DEFAULT` (`schedule/Schedule:24-30`): IDLE 10, WORK 2000, MEET 9000, IDLE 11000, REST 12000. Bebé: IDLE 10, PLAY 3000, IDLE 6000, PLAY 10000, REST 12000.
- Registo em `Villager.registerBrainGoals` (`Villager:229-259`). WORK só ativa com JOB_SITE presente (`:235-240`). CORE sempre ativa (`:243`).
- WORK = `VillagerGoalPackages.getWorkPackage` (`:53-82`): `WorkAtPoi`, `StrollAroundPoi`, `HarvestFarmland`, `SetWalkTargetFromBlockMemory(JOB_SITE)`.
- `refreshBrain` (`Villager:222-227`) corre em mudança de idade, no load de NBT e em reset/assign de profissão. Se as memórias sobrevivem: **a verificar** (depende de `Brain`).

## Pontos de injeção (mixins em `common`)

| Necessidade | Alvo | Nota |
|---|---|---|
| (a) comportamentos extra no WORK | `VillagerGoalPackages.getWorkPackage` (`:53`), `@ModifyReturnValue` | por profissão; os comportamentos têm de ler a profissão/JOB_SITE do aldeão |
| (a) alternativa por entidade | `Villager.registerBrainGoals` (`:229`), à volta do `addActivityWithConditions(WORK…)` | |
| (b) bloquear aquisição (só se for preciso) | `Villager.registerBrainGoals` à volta de `getCorePackage` (`:243`), ou `VillagerGoalPackages.getCorePackage` (`:28`) | provavelmente desnecessário (conclusão 1) |
| (c) código por tick de servidor | `Villager.customServerAiStep` (`:278`), `@Inject` HEAD ou TAIL | `tick()` (`:319`) corre também no cliente: evitar |

Nomes Mojmap/Parchment (o `common` compila contra estes). Os mixins vivem em `common`, sem imports de loader; cada loader só referencia o `*.mixins.json`.

## A verificar em runtime (spike prático, início do passo 6)

1. `PoiManager.take(HOME, …)` + `setMemory(HOME)`: outro aldeão não recebe a mesma cama? (`VillagerMakeLove.takeVacantBed` usa `take`).
2. Memórias HOME/JOB_SITE sobrevivem a `refreshBrain` e ao reload do mundo?
3. Cama partida: o ticket é libertado sem `release` explícito?
4. `PoiCompetitorScan`: o posto perdido fica com ticket preso?
