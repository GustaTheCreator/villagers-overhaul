# Context
Updated: 2026-12-14
## Goal now
MVP definido (ver `PRD.md`): nomes, casa/cama próprias e agenda diária com 3 profissões, só NeoForge.
## Status (done / in progress / blocked)
- Done: visão, pilares, arquitetura e decisões iniciais (ver `docs/decisions.md`); nota Obsidian `PersonalProjects/Minecraft/Villagers Overhaul`.
- In progress: ficheiros base do projeto (`project-init`).
- Sem código nem build ainda.
## Next steps
Plano aprovado em `docs/mvp-plan.md` (passos, casos limite, riscos). Próximo: passo 1, scaffold Gradle `common` + `neoforge`.
## Open questions
- Nenhuma para o MVP.
## Gotchas
- Simulação só com chunks carregados: é preciso catch-up ao carregar a vila.
- A IA vanilla gere camas, trabalho e trocas; será preciso substituir partes por mixins/eventos.
