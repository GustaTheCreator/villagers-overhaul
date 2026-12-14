# Architecture
## Overview
Multi-loader (NeoForge + Fabric). Toda a lógica vive em `common`, sem imports de loader, e fala com o Minecraft por interfaces finas (`Platform`, `VillagerAccess`, `WorldAccess`). Cada loader só regista entidades, eventos, config, rede e dados.
## Components and responsibilities
- Identidade: nome, família, idade, traços (NBT/attachment; nomes em datapack).
- Vila: entidade lógica persistente (`SavedData`): casas, camas, postos, população, stocks, prosperidade.
- Propriedade: atribuição casa/cama/posto; substitui POIs vanilla para dormir e trabalhar.
- Agenda: blocos horários por profissão e traço; tarefas visíveis.
- Calendário: dia → semana → mês → ano em dias MC; dispara eventos.
- Necessidades: consumo/produção por habitante.
- Blueprints autónomos: escolhe blueprint e terreno, constrói por fases gastando stock.
- Relações/memória e diálogo.
- Economia: trocas por reputação e stock.
## Data model / storage
Estado da vila em `SavedData`; estado do villager em NBT/attachment; conteúdo em JSON/datapack. TODO: esquemas.
## Key flows
TODO: ciclo de agenda, catch-up ao carregar, ciclo de construção.
## External services / integrations
Nenhum. Compatibilidade com a IA vanilla de villagers por mixins/eventos.
## Constraints and trade-offs
Ver `docs/decisions.md`. Simulação reduzida (LOD) longe do jogador.
## Directory layout
`common/` (lógica + mixins, só vanilla via ModDevGradle), `neoforge/` (registo) — Gradle multi-projeto, base MultiLoader-Template 1.21.1. `fabric/` entra depois do MVP.
