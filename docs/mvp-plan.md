# Plano do MVP (aprovado 2026-12-14)

Âmbito: ver `PRD.md`. Minecraft 1.21.1, só NeoForge testado, `common` sem imports de loader (compila contra o vanilla com mapeamentos Mojang).

Pressupostos: Java 21; mod ID `villagers_overhaul`; no MVP "casa" = uma cama por villager, a família é só o apelido.

Abordagem: reaproveitar o `Brain` vanilla (escrever `HOME`/`JOB_SITE` a partir das nossas atribuições, bloquear a re-reivindicação vanilla, acrescentar comportamentos à atividade `WORK`). Estado do villager por mixin no NBT com interface "duck", em `common`.

## Passos

1. **Scaffold.** Gradle `common` + `neoforge`, Java 21. Verificação: `./gradlew build`; `runClient` mostra o mod; `common` não importa `net.neoforged`.
2. **Spike da IA vanilla 1.21.1** (só leitura): `Villager`, `VillagerGoalPackages`, `AcquirePoi`, `SleepInBed`, `Schedule`, POIs. Resultado: `docs/villager-ai-hooks.md` com o ponto de injeção para dormir, trabalhar e reivindicar.
3. **Identidade** (paralelo com 4). `VillagerIdentity`, gerador puro de nomes (JSON em datapack), mixin NBT, nome visível. Verificação: JUnit (mesma semente, mesmo nome; sem duplicados na vila) e GameTest (nome persiste após guardar e recarregar).
4. **Registo da vila** (paralelo com 3). `VillageRegistry` (`SavedData` por nível), claims cama→dono e posto→dono, adoção de aldeias vanilla por varrimento de POIs. Verificação: GameTest em aldeia gerada, todas as camas registadas.
5. **Atribuição** (depois de 3 e 4). Algoritmo puro: cama livre mais próxima, posto por profissão, sem-abrigo marcado. Verificação: JUnit com os casos abaixo.
6. **Aplicação** (depois de 2 e 5). Escrever `HOME`/`JOB_SITE`, bloquear re-reivindicação vanilla. Verificação: GameTest em que uma cama livre ao lado não é usada.
7. **Tarefas visíveis** (3 em paralelo, um ficheiro por profissão). Fazendeiro: leva comida ao celeiro (o vanilla já planta e colhe) [implementado só como enxada na mão + partículas; transporte ao celeiro por fazer]. Ferreiro: forja e bigorna com partículas e som. Bibliotecário: arruma livros e lê na estante. Verificação: um GameTest por profissão.
8. **Persistência e config.** GameTest de guardar e recarregar; config mínimo (ligar/desligar tarefas).
9. **Fecho.** `AGENTS.md` com comandos, `CONTEXT.md`, nota do Obsidian, Graphify (já há código).

## Casos que ninguém testa (cada um tem teste no passo indicado)

| Caso | Passo | Resultado esperado |
|---|---|---|
| Mais villagers do que camas | 5 | os excedentes ficam marcados como sem-abrigo; nenhum partilha cama |
| Jogador parte a cama atribuída | 5, 6 | claim libertado; villager reatribuído se houver cama livre, senão sem-abrigo |
| Jogador dorme na cama de um villager | 6 | o villager não a perde nem fica preso; sem exceção ao reatribuir |
| Villager morre | 4, 5 | cama e posto libertados e reatribuíveis |
| Bloco de trabalho removido | 5, 6 | posto libertado; o villager não fica com `JOB_SITE` inválido |
| Villager muda de profissão (incl. zombie curado) | 5 | posto antigo libertado, novo posto atribuído; nome e cama mantêm-se |

## Riscos

| Risco | Impacto | Mitigação |
|---|---|---|
| Bloquear a re-reivindicação vanilla exige mais mixins do que o previsto | passo 6 maior; frágil entre versões | spike no passo 2; se for grande, reavaliar o plano antes do passo 6 |
| ~~Template multi-loader e compilação de `common` contra o vanilla não verificados~~ | resolvido 2026-12-14: ver "Base multi-loader" | confirmar com `./gradlew build` no passo 1 |
| Documentação NeoForge indexada é da versão atual, não da 1.21.1 | assinaturas erradas (`SavedData`, `ResourceLocation`) | confirmar sempre contra o código 1.21.1 |
| Varrimento de POIs em aldeias adotadas pode ser lento ou incompleto | camas não registadas | limitar a chunks carregados, testar em aldeia vanilla gerada |
| Estado no NBT por mixin perde-se se a classe do villager mudar | perda de identidade | interface "duck" estreita e teste de persistência no passo 8 |

## Notas da referência (Settlements-Alpha, lido 2026-12-14; só para aprender, sem copiar código)

- **Reivindicar cama:** `PoiManager.take(...)` num POI `HOME` livre, com verificação de alcance do caminho, e depois `brain.setMemory(MemoryModuleType.HOME, GlobalPos)`. É o mesmo padrão do vanilla `VillagerMakeLove.takeVacantBed`.
- **Ticket do POI:** `PoiManager.release(pos)` liberta-o. Os tickets são guardados com o mundo, por isso um ticket reivindicado e nunca libertado fica preso até a cama ser partida. Libertar sempre quando o villager morre ou perde a cama.
- **Atividade:** o Settlements escolhe a atividade a cada segundo (`ActivityArbiter`) e chama `brain.setActiveActivityIfPossible`. As reativas (pânico, raide, sino) têm prioridade sobre a rotina diária, e os bebés usam o horário vanilla. No MVP não replicamos o árbitro: mantemos o `Schedule` vanilla e só acrescentamos comportamentos à atividade `WORK`.
- **Hipótese (spike 2026-12-14: confirmada em leitura estática, runtime por verificar em `docs/villager-ai-hooks.md`):** se o villager tiver o ticket do POI e a memória `HOME`, o vanilla não volta a reivindicar outra cama. Se for verdade, o bloqueio por mixin do passo 6 pode ser desnecessário.
- Não estão no futuro do Settlements: crescimento da vila em tempo de jogo (só "Building upgrades" como ideia). Têm um `WorldCalendar`/`CivilTime` para o dia; não verifiquei se tem semanas ou meses.

## Base multi-loader (verificado 2026-12-14)

- Ponto de partida do passo 1: branch `1.21.1` de [jaredlll08/MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template) (licença CC0, sem restrições; último commit 2026-10-01). Módulos `common`, `fabric`, `neoforge` e `forge`; apagamos `forge`, e `fabric` fica por testar no MVP.
- `common` compila contra o Minecraft vanilla com o ModDevGradle em "Vanilla-mode": `neoForge { neoFormVersion = ... }`, sem NeoForge. Para 1.21.1 o template usa `neo_form_version=1.21.1-20240808.144430`, e mapeamentos Parchment.
- Mixins vivem em `common` (`compileOnly` do Sponge Mixin e MixinExtras, que os dois loaders já incluem). Cada loader tem o seu `*.mixins.json` e declara o de `common`.
- Acesso ao loader por serviços (`ServiceLoader`): interface em `common` (`platform/services/IPlatformHelper`), implementação em cada loader.
- Versões do template já desatualizadas: NeoForge `21.1.80` (a última 21.1.x é a `21.1.268`) e Fabric API/Loader `0.109.0`/`0.16.9`. Atualizar no passo 1 e ver a compatibilidade.
- Limite: no Vanilla-mode só correm `client`, `server` e `data`; a lógica de `common` só se testa a correr o jogo através do módulo `neoforge`. Lógica pura em `common` testa-se com JUnit.
