---
tipo: projeto
area: "Automa??o / Educa??o / Backend Java"
status: "Conclu?do"
prioridade: m?dia
tags: [java, spring-boot, backend, frontend, automacao]
repositorio: "https://github.com/HenriqueFreitas03/StudyNotify"
site:
---

# StudyNotify

## Objetivo
Plataforma local de estudos e notifica??es para o perfil ?nico "Henrique". Centraliza conte?dos de estudo (resumos, quest?es, flashcards, exerc?cios), organiza por t?picos/trilhas e apoia a rotina com checklist, notifica??es web (SSE) e lembretes por e-mail opcionais.

## Problema que resolve
- Evitar perda de rotina de estudo quando o computador/rede n?o est?o dispon?veis da forma esperada (lembretes por e-mail opcionais) e manter um fluxo local de estudo organizado.
- Reunir ingest?o de conte?do, pr?tica (quest?es/flashcards/exerc?cios) e acompanhamento de progresso em um ?nico lugar.

## P?blico-alvo
- Uso pessoal (Henrique) como estudante de desenvolvimento/backend.

## Funcionalidades
- [x] Checklist de estudo com item gatilho e notifica??es web via SSE.
- [x] Notifica??o por e-mail opcional (configur?vel) e fila/retentativa de envio.
- [x] CRUD de t?picos/mat?rias com seed inicial.
- [x] Banco de quest?es, quiz, hist?rico de tentativas e m?tricas por t?pico.
- [x] Ingest?o de documentos (PDF/MD/TXT) e extra??o de artigos por URL.
- [x] Resumos, destaques e flashcards; revis?o espa?ada (SM-2 simplificado) com fila "Revisar hoje".
- [x] Ingest?o RSS/feeds e cria??o de rascunhos de quest?es (QuestionDraft) com aprova??o manual.
- [x] Roadmap visual por trilhas (backend, frontend, fundamentos, system-design, engenharia-software-ia) com progresso, pr?ximo recomendado e soft-lock.
- [x] Plano de estudo "Hoje" persistido (tarefas/progresso), leitura paginada, conclus?o de exerc?cios e auto-conclus?o de n?.
- [x] Cobertura/enriquecimento de conte?do (CCS) e curadoria de links.
- [x] M?todos de estudo (Pomodoro/Feynman/runner) e planejamento de sess?es.
- [x] Busca global e exporta??o de progresso/backup local.
- [x] Observabilidade (Actuator) e prote??o opcional por API key; CORS configur?vel.

## Tecnologias
- Java 17, Maven, Spring Boot 3.2.5.
- Spring Web, Validation, Data JPA, Mail, Thymeleaf (templates de e-mail), Retry/AOP, Async/Scheduling.
- Persist?ncia: H2 (dev/padr?o; file-based opcional) e PostgreSQL + Flyway (perfil `prod`).
- Frontend separado: React + Vite + TypeScript (`frontend/`).
- Testes: JUnit 5, Mockito, Awaitility.

## Arquitetura / componentes
- Backend Spring Boot (`src/main/java/org/example/`): controllers REST (`/api/*`), services, entities/repositories JPA, scheduler de fila de e-mail e ingest?o.
- Frontend React em `frontend/` consumindo a API (SSE para notifica??es).
- Armazenamento local de uploads em `./data/uploads`; banco H2 em mem?ria ou arquivo (`./data/studynotify`) conforme configura??o.
- Perfil `prod` com PostgreSQL/Flyway; perfis `dev`/`prod` documentados no `PROJECT.md`.

## Etapas
- [x] Etapa 1: Estrutura base local e perfil (persist?ncia JPA/H2, perfil Henrique, dashboard, t?picos).
- [x] Etapa 2: Banco de quest?es, resolu??o, m?tricas/hist?rico.
- [x] Etapa 3: Documentos/artigos, resumos, destaques e flashcards.
- [x] Etapa 4: Pomodoro, Feynman, planejamento de sess?es.
- [x] Etapa 5: LLM restrito a d?vidas espec?ficas (`POST /api/llm/ask`) com contexto local.
- [x] Etapas A-D: Roadmap visual por trilhas (grafo, UI, progress?o, curadoria).
- [x] Etapas E-I: SRS/adaptativo, plano di?rio, curadoria autom?tica, PostgreSQL/Flyway/seguran?a/observabilidade, UX (busca/atalhos/export).
- [x] Etapa J: Plano de estudo di?rio persistido, leitura paginada, conclus?o de exerc?cios, auto-DONE do n? e cobertura de conte?do.
- [ ] (Opcional / futuro) Gera??o de conte?do com LLM local para rascunhos de quest?es/roadmaps com revis?o humana (ver "Poss?vel melhoria futura").

## Decis?es e observa??es
- 2026-12-17: Estado real do projeto verificado no reposit?rio local (`PROJECT.md`): escopo planejado das Etapas 1-5 e A-J marcado como conclu?do.
- 2026-12-17: Modo single-user (Henrique), sem autentica??o de usu?rio no escopo atual; API key opcional para prote??o do REST (a definir conforme ambiente).
- 2026-12-17: Notifica??o por e-mail depende de configura??o de provedor/senha de app; hospedagem remota para envio com PC desligado permanece como possibilidade/a definir (n?o implementada como decis?o de deploy).
- 2026-12-17: Conte?do curado referencia documenta??es oficiais (MDN, Oracle/Dev.java, Spring, PostgreSQL, etc.); valida??o humana continua necess?ria para material gerado/ingerido.

## Pr?ximas a??es
- [ ] **Planejar/implementar Etapa K (nova):** conte?do profundo + atividade do dia integrada ao roadmap (ver `PROJECT.md` no repo).
- [ ] K0: definir crit?rios de conclus?o do n? (leitura/quest?es/%acerto/exerc?cios/revis?o) ? a definir.
- [ ] K1: ampliar cobertura por n? (resumo CCS profundo, quest?es, flashcards, exerc?cios, docsUrl) e gerar relat?rio por roadmap.
- [ ] K2: curar conte?do profundo nos n?s priorit?rios (prioridade a definir; sugest?o: fundamentos/backend).
- [ ] K3: fazer "Hoje" operar por roadmap selecionado com pacote completo do n? (n?o s? 1 resumo/1 exerc?cio).
- [ ] K4: concluir n? pelas atividades do dia (progresso por crit?rios), mantendo consulta avulsa.
- [ ] K5: evoluir busca global para conte?do avulso (quest?es/exerc?cios/flashcards/resumos/n?s) com filtros.
- [ ] Validar o build/testes localmente (`mvn test`, `npm run build` em `frontend/`) no ambiente atual.
- [ ] Definir se haver? deploy/hospedagem remota para lembretes com PC desligado (provedor, custo, seguran?a) ? a definir.
- [ ] Definir provedor de e-mail/credenciais para uso real (App Password/SMTP) ? a definir.
- [ ] (Opcional) Avaliar gera??o assistida por LLM local com fluxo rascunho -> revis?o -> aprova??o (sem gera??o massiva autom?tica).

## Rela??es
- [[Desk Assistant]] (poss?vel exibi??o de lembretes no dispositivo f?sico ? a definir).
- [[Agent Monitor]] (poss?vel monitoramento de automa??es ? a definir).
- [[Homelab para Hospedagem]] (poss?vel hospedagem remota ? a definir).

## Handoff (2026-12-17)
- O que foi feito: nota atualizada para refletir o estado real do reposit?rio (escopo 1-5 e A-J conclu?do conforme `PROJECT.md`); agentes do projeto em `.opencode/agents/` atualizados com acesso/contexto do vault Obsidian.
- O que ficou pendente: valida??o local de build/testes, decis?es de deploy/hospedagem e provedor de e-mail, e eventual melhoria opcional de LLM local para rascunhos.
- Arquivos/notas afetadas: `Projetos/StudyNotify.md`, `Dashboard.md` (linha do projeto), e no repo: `.opencode/agents/planner.md`, `.opencode/agents/coder.md`, `.opencode/agents/reviewer.md`.


### Handoff (2026-12-17 - planejamento Etapa K)
- O que foi feito: planejada a Etapa K no `PROJECT.md` (repo) para integrar roadmap + atividade do dia + conte?do profundo; pr?ximas a??es atualizadas nesta nota.
- O que ficou pendente: validar crit?rios de conclus?o do n? (K0), decidir prioridade de trilhas e implementar K1-K6.
- Arquivos/notas afetadas: `Projetos/StudyNotify.md` (vault), `PROJECT.md` (repo), `.opencode/agents/*` (repo).
