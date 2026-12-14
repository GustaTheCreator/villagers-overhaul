# Villagers Overhaul

Mod de Minecraft 1.21.1 (NeoForge; Fabric depois) que dá vida aos villagers, inspirado em Skyrim e Red Dead Redemption 2.

## O que faz (MVP)

- **Nomes:** cada villager recebe um nome persistente, único na vizinhança.
- **Cama própria:** cada villager reivindica uma cama e mantém-na; o vanilla não lha troca. Se a cama for partida ou o villager morrer, a posse é libertada.
- **Trabalho visível:** agricultor, bibliotecário e ferreiro (armeiro, ferreiro de armas e de ferramentas) seguram a ferramenta do ofício e mostram partículas e sons junto ao posto.

Fora do MVP: calendário, necessidades da vila, construção autónoma, comércio por reputação (ver `PRD.md`).

## Configuração

Ficheiro `villagers_overhaul-common.toml`:

| Opção | Por omissão | Efeito |
|---|---|---|
| `workTasks` | `true` | Liga ou desliga as tarefas visíveis de trabalho |

## Desenvolvimento

Requer **JDK 21** em `JAVA_HOME` (o JDK 25 não funciona com o Gradle 8.10 do wrapper).

```
./gradlew build                          # compila e corre os testes JUnit
./gradlew :neoforge:runGameTestServer    # GameTests (atribuição de camas, tarefas de trabalho)
./gradlew :neoforge:runClient            # cliente de desenvolvimento
./gradlew :neoforge:runServer            # servidor de desenvolvimento
```

Estrutura: `common/` (lógica e mixins, só código vanilla), `neoforge/` (registo, config e GameTests). Detalhes em `ARCHITECTURE.md`; o plano em `docs/mvp-plan.md`; como a IA vanilla é interceptada em `docs/villager-ai-hooks.md`.

## Licença

Por decidir (por agora, todos os direitos reservados).
