# Decisions
2026-12-13 — NeoForge e Fabric com lógica comum modular (`common` sem imports de loader) — poucas alterações entre loaders e versões
2026-12-13 — Calendário em dias MC, valores no config — sem comprimir à força; o jogador ajusta
2026-12-13 — Vila evolui por blueprints autónomos guiados pelas necessidades (habitantes, comida) — vila reage à própria situação
2026-12-14 — Adotar aldeias vanilla existentes (não só as geradas pelo mod) — mod útil em mundos já criados
2026-12-14 — Trocas por reputação e stock da vila/villager — liga economia e relações ao jogador
2026-12-14 — Nascimento e morte configuráveis — permite jogar sem perdas de villagers
2026-12-14 — MVP = nomes + casa/cama próprias + agenda diária visível com 3 profissões; sem calendário, necessidades nem construção autónoma — valida o núcleo antes do maior risco técnico
2026-12-14 — MVP testado só em NeoForge; `common` mantém-se sem imports de loader e Fabric entra depois — reduz configuração e testes iniciais
2026-12-14 — Minecraft 1.21.1 — versão escolhida pelo utilizador
2026-12-14 — MVP com fazendeiro, ferreiro e bibliotecário — três profissões com postos e tarefas distintas para validar o sistema de agenda
2026-12-14 — Tarefas visíveis do MVP: fazendeiro planta/colhe e leva comida ao celeiro; ferreiro trabalha na forja e martela a bigorna; bibliotecário arruma livros e lê na estante — uma tarefa distinta por posto
2026-12-14 — Estado do villager guardado por mixin NBT com interface duck em common — serve NeoForge e Fabric sem reescrever (attachments são específicas do loader)
2026-12-14 — Reaproveitar o Brain vanilla (escrever HOME/JOB_SITE, bloquear re-reivindicação, comportamentos em WORK) em vez de substituir a IA — menos código e mais compatível
2026-12-14 — Plano do MVP aprovado, com casos limite e riscos em docs/mvp-plan.md — rastreável e testável por passo
2026-12-14 — Mod separado do Settlements-Alpha (referência, não fork) — visão diferente: villagers vanilla adotados, multi-loader, calendário, crescimento por necessidades
2026-12-14 — Sem LLM nesta fase — fora do âmbito; reavaliar mais tarde
2026-12-14 — Não copiar código do Settlements-Alpha (GPL-3.0); só aprender padrões — copiar obrigaria o nosso mod a GPL-3.0; licença do nosso mod por decidir
2026-12-14 — Base do projeto: branch 1.21.1 do MultiLoader-Template (CC0) sem o módulo forge; mixins em common — template mantido, com common em Vanilla-mode do ModDevGradle e serviços por loader
2026-12-14 — Não bloquear a aquisição vanilla de HOME/JOB_SITE por mixin; atribuir os nossos e reatribuir quando o vanilla os limpar — AcquirePoi só corre com a memória ausente (spike, docs/villager-ai-hooks.md)
2026-12-14 — Nome do villager guardado no CustomName vanilla (já persiste em NBT); mixin NBT só quando houver mais campos de identidade — evita mixin desnecessário
2026-12-14 — VillageRegistry guarda só claims (cama/posto → dono); camas vanilla são descobertas por varrimento de POIs, não copiadas — evita estado duplicado que dessincroniza quando o jogador parte camas
2026-12-14 — Um repo multi-módulo (common + loaders), um branch por versão do Minecraft; sem repo por loader — evita duplicar lógica; mod renomeado sem 'neoforge' no título
2026-12-14 — Tarefas visíveis do MVP = ferramenta na mão + partículas/sons no posto (sem transporte de comida do fazendeiro) — versão mínima verificável por GameTest; transporte fica para depois
2026-12-14 — README em inglês; docs internos (PRD, plano, contexto) em pt-PT — README é a face pública do repo
