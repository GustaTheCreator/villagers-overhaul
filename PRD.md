# PRD — Villagers Overhaul
## Problem
Os villagers vanilla dormem em qualquer cama, não vivem perto do posto de trabalho, só andam sem propósito, não têm nome e a vila nunca muda.
## Users
Jogadores de Minecraft (NeoForge/Fabric) que querem vilas vivas ao estilo Skyrim/RDR2. Primeiro utilizador: o autor.
## Goals / Non-goals
Goals: villagers como NPCs com identidade, casa/cama própria, rotina diária, calendário e vila que cresce.
Non-goals do MVP: calendário e eventos, necessidades da vila, construção autónoma, relações/rumores, economia de trocas, nascimento/morte, Fabric (entra depois).
## Requirements
1. Cada villager tem nome, família, idade e traços.
2. Cada villager reclama uma casa e uma cama e só dorme aí.
3. Villagers com profissão trabalham no posto da profissão e fazem tarefas visíveis.
4. Rotina diária por horário (acordar, comer, trabalhar, socializar, jantar, dormir).
5. Calendário dia/semana/mês/ano em dias MC, configurável.
6. A vila constrói casas e campos por blueprints, conforme as necessidades.
7. Aldeias vanilla existentes são adotadas.
8. Trocas por reputação e stock.
9. Reputação e memória do jogador; rumores; diálogo contextual.
10. Nascimento e morte configuráveis.
## Acceptance criteria
MVP (requisitos 1–4, só NeoForge, Minecraft 1.21.1, 3 profissões: fazendeiro, ferreiro, bibliotecário):
- Numa vila vanilla existente, cada villager recebe nome e uma casa e cama próprias, e só dorme aí.
- Cada villager das 3 profissões vai ao seu posto de manhã, faz a sua tarefa visível e volta a casa à noite:
  - fazendeiro: planta, colhe e leva comida ao celeiro;
  - ferreiro: trabalha na forja e martela a bigorna;
  - bibliotecário: arruma livros e lê na estante.
- Persiste ao guardar e recarregar o mundo.
- Os testes automáticos do projeto passam. TODO: comando.
## Milestones
Ver roadmap em `PersonalProjects/Minecraft/Villagers Overhaul` (Obsidian): fundação → casa/cama → agenda → calendário → economia → blueprints → relações → polimento.
## Risks / assumptions
Chunks descarregados, performance, construção autónoma, compatibilidade com a IA vanilla, escolha de versão.
