# Context
Updated: 2026-12-14
## Goal now
MVP definido (ver `PRD.md`): nomes, casa/cama próprias e agenda diária com 3 profissões, só NeoForge.
## Status (done / in progress / blocked)
- Done: visão, pilares, arquitetura e decisões iniciais (ver `docs/decisions.md`); nota Obsidian `PersonalProjects/Minecraft/Villagers Overhaul`.
- Done: passo 1 (scaffold Gradle `common` + `neoforge`, `./gradlew build` OK em JDK 21, mod carrega no servidor NeoForge). Repo privado: https://github.com/GustaTheCreator/villagers-overhaul (branch `main`).
- Done: passo 2 (spike estático, `docs/villager-ai-hooks.md`): com HOME/JOB_SITE atribuídos por nós o vanilla não reivindica outros; mixin de bloqueio provavelmente desnecessário.
## Next steps
Plano aprovado em `docs/mvp-plan.md` (passos, casos limite, riscos). Próximo: passos 3 e 4 em paralelo. Requer JDK 21 (o JDK 25 do sistema não foi testado).
## Open questions
- Nenhuma para o MVP.
## Gotchas
- Simulação só com chunks carregados: é preciso catch-up ao carregar a vila.
- A IA vanilla gere camas, trabalho e trocas; será preciso substituir partes por mixins/eventos.
