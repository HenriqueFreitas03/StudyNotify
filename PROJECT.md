# StudyNotify - Etapa K: Conteúdo profundo + Atividade do Dia integrada ao Roadmap

## Status
- **Estado**: EM DESENVOLVIMENTO (Etapa K implementada e validada; Etapa L implementada e validada; decisões de hospedagem/credenciais `a definir`; prontidão de conteúdo real agora controlada via L1)
- **Objetivo**: Garantir conteúdo real nos nós do roadmap, definir o fluxo após concluir um nó (próximo no mesmo dia) e oferecer um roadmap visual integrado à atividade do dia.

## Objetivo Geral
Transformar a "Atividade do dia" do roadmap em experiência guiada e profunda, em vez de apenas leitura + 1 exercício avulso. Cada nó topic vira um "Study Pack" completo e consultável avulso.

## Problema Atual (contexto)
- `StudyPlanService` cria plano por (dia, `roadmapSlug`) e resolve 1 nó (next recommended).
- Tarefas atuais: `READ_CONTENT`, `ANSWER_QUESTIONS`, `DO_EXERCISE` (1 exercício), `REVIEW_FLASHCARDS`, `COMPLETE_NODE`.
- O nó conclui quando as demais tarefas concluem, mas o pacote de estudo do nó é raso: 1 resumo + questões por tópico + 1 exercício.
- Não há critério de quiz (acerto mínimo 70%).
- Não há conjunto guiado por nó além do next node.
- Busca (`/api/search`) não cobre exercícios/questões/flashcards.
- Conteúdo existe, mas a profundidade/consistência por nó é desigual.

## Resultado Esperado
- Cada roadmap tem sua atividade do dia (plano do dia vinculado ao slug do roadmap selecionado).
- O usuário completa o roadmap principalmente pelas atividades do dia (ler + praticar + responder + revisar), não só marcando documentação.
- Cada nó topic vira um "Study Pack" completo e consultável avulso.
- Conteúdo mais profundo (documentação/guia), com exemplos, erros comuns, referências oficiais e prática.

## Modelo Alvo (incremental)

### K1 - Study Pack por nó (conteúdo)
- `RoadmapNode` (já tem `summaryId`, `topicId`, `docsUrl`): manter como âncora.
- Nova convenção: usar `topicId` do nó como chave do pacote e armazenar composição por consultas + metas.
- Conteúdo mínimo por TOPIC (coverage):
  - 1 resumo principal CCS aprofundado (seções: visão geral, conceitos-chave, como funciona, exemplo prático, erros comuns/trade-offs, quando usar/evitar, checklist, referências oficiais).
  - >= 8 questões (misto: conceito/cenário/armadilha) com explicação.
  - >= 5 flashcards.
  - >= 2 exercícios (1 guiado + 1 aplicação) com enunciado, critérios, dica/solução.
  - `docsUrl` oficial válida.

### K2 - Atividade do dia por roadmap (execução)
- `StudyPlan` já é por (data, `roadmapSlug`): manter; expor seleção de roadmap na UI "Hoje".
- Expandir tarefas do plano por nó:
  - `READ_CONTENT` (resumo principal; progresso por páginas).
  - `ANSWER_QUESTIONS` (quiz do nó/tópico; registrar acertos/total do dia).
  - `DO_EXERCISE` (1..N exercícios do nó; rastrear conclusão por exercício).
  - `REVIEW_FLASHCARDS` (revisão SRS do tópico).
  - `COMPLETE_NODE` (só quando critérios mínimos cumpridos).
- Critérios de conclusão do nó (configuráveis, defaults):
  - leitura concluída;
  - >= X questões respondidas no dia para o tópico do nó;
  - >= Y% de acerto no quiz do nó (default: 70%);
  - >= 1 exercício concluído;
  - revisão de flashcards devidos concluída (ou 0 devidos).
- `StudyPlanService`: montar tarefas com base no pacote real do nó (contagens disponíveis), registrar progresso por fonte (reading/question attempts/exercise completions/flashcard reviews).

### K3 - Conteúdo avulso e busca
- Manter conteúdo consultável fora do plano: páginas/abas de Resumos, Questões, Flashcards, Exercícios, Roadmap.
- Evoluir `/api/search?q=` para busca unificada com tipo (`summary|question|flashcard|exercise|node|topic`) e filtros simples (`topicId`, `roadmapSlug`, `difficulty`).
- UI: busca global com agrupamento por tipo e ação ("abrir", "praticar").

### K4 - Conclusão por atividades
- Concluir nó pelas atividades do dia (progresso por critérios), mantendo consulta avulsa.
- Exibir progresso claro (x/y, % acerto).

### K5 - Busca avulsa unificada
- Filtros por tipo/tópico/roadmap; abrir/praticar conteúdo fora do plano.

### K6 - QA/validação
- `mvn test` e `npm run build` passam.
- Validação manual do fluxo "Hoje → nó → concluir → próximo".

## Arquivos a criar/alterar (previsão)

Backend:
- `StudyPlanService.java` - montar tarefas por pacote do nó; critérios de conclusão; suporte a múltiplos exercícios/quiz por nó.
- `StudyPlanTask.java` - (se necessário) campos para meta extra (`minScore`/`metadata`/`targetExerciseCount`); manter compatibilidade `ddl-auto=update`.
- `ContentCoverageService.java` - ampliar coverage por nó: questões por nó, exercícios por nó, flashcards por nó, docsUrl, profundidade CCS.
- `SearchController.java` - filtros/tipos; incluir exercícios/questões/flashcards.
- `CuratedContentSeedService.java` / `ContentSeedWriter.java` / `*SeedService` - ampliar conteúdo curado por tópico/nó (mais questões/exercícios/flashcards/resumos profundos).
- `RoadmapSeedService.java` - garantir seed de roadmaps com nós prioritários.

Frontend:
- `StudyPage.tsx` - aba "Hoje" por roadmap; checklist de atividades; estado de conclusão; acesso avulso.
- `RoadmapView.tsx` - mostrar pacote do nó (resumo, questões, exercícios, flashcards, docs) e CTA "estudar no plano do dia".
- `api.ts` - novos endpoints/filtros.

Documentação/planejamento:
- `PROJECT.md` (este plano).
- Nota Obsidian `Projetos/StudyNotify.md` (status/anotações).

## Etapas de Implementação (incrementais)
- [x] K0 - Levantamento/contrato: mapear payload atual do "Hoje" e da UI; definir critérios mínimos de conclusão do nó (70% de acerto confirmado com usuário).
- [x] K1 - Cobertura/curadoria de conteúdo por nó: `ContentCoverageService` mede e preenche o pack (8 questões / 5 flashcards / 2 exercícios) com relatório por roadmap; `CuratedTopicAlias` liga os títulos dos nós ao catálogo curado, eliminando o conteúdo genérico (teste de seed validado).
- [x] K2 - Curadoria/seed de conteúdo profundo: completar nós prioritários (fundamentos/backend) com resumo CCS profundo + questões + flashcards + exercícios + docsUrl (cobertura 100% em todas as trilhas).
- [x] K3 - Plano do dia por roadmap: UI seleciona roadmap; `StudyPlanService` gera tarefas do pacote do nó; múltiplos exercícios/questões rastreáveis (validação manual "Hoje → nó → concluir → próximo" ok).
- [x] K4 - Conclusão por atividades: completar nó pelas atividades do dia (não só leitura); exibir progresso claro (x/y, % acerto) - gate quizMet + hasContentStatus ok.
- [x] K5 - Busca avulsa unificada: `SearchController` com normalização sem acentos, `limit`/`hasMore`, `roadmapSlug` exato e `sourceUrl`; 7 testes de controller; UI com agrupamento por tipo, estados erro/vazio, anti-race e ações abrir/praticar/revisar.
- [x] K6 - QA/validação: testes service/controller, `mvn test` (181 testes, 0 falhas/erros) e `npm run build` em `frontend/` passando; fluxo "Hoje → nó → concluir → próximo" validado manualmente em etapa anterior.

## Critérios de Aceite
- [x] Selecionar um roadmap em "Hoje" gera/mostra plano do dia daquele roadmap (K3, validação manual registrada).
- [x] O plano do dia mostra pacote do nó atual: resumo, questões, flashcards e exercícios com progresso (K3/K4).
- [x] Concluir as atividades requeridas marca o nó como DONE e avança o próximo recomendado (K4: gate `quizMet` + `hasContentTasks`).
- [x] Cada nó TOPIC dos roadmaps prioritários atinge metas mínimas de conteúdo (summary CCS + questões + flashcards + exercícios + docsUrl; cobertura 100% nas trilhas).
- [x] Busca global encontra conteúdo avulso por tipo (incluindo questões/exercícios/flashcards) e permite abrir/praticar (K5, 7 testes de controller).
- [x] `mvn test` (181 testes) e `npm run build` passam; sem regressão no fluxo atual.

## Decisões Registradas
- 70% de acerto mínimo no quiz para concluir o nó (configurável via `studynotify.study-plan.min-quiz-score:70`).
- Prática avulsa conta para progresso do dia quando o tópico coincide com o nó do plano (default adotado).
- Defaults de cobertura por nó: 8 questões / 5 flashcards / 2 exercícios.
- K1: `CuratedTopicAlias` mapeia títulos específicos dos nós (ex.: "HTTP, DNS e redes") para as chaves macro do catálogo curado — sem novas entidades, migrations ou libs.
- Busca: `limit` configurável (default 15, máximo 50), `hasMore` por grupo, `roadmapSlug` comparado com `equalsIgnoreCase`, e `sourceUrl` exposto nos resumos.
- Robustez: parâmetros/JSON inválidos retornam 400; comparação da API key em tempo constante e filtro usa `getServletPath()` (funciona sob context-path); conclusão de exercício preserva `note/url` quando omissos.
- Deploy/config: console H2 desligado por padrão (`dev` habilita); Actuator em produção expõe apenas `health,info`; CORS padrão vazio em produção (= same-origin); `.env.example` documentado e `.env` fora do Git.
- Pós-review (2026-12-21): `EnvLoader` não sobrescreve `spring.profiles.active` definido explicitamente; "Praticar" na busca carrega o quiz com filtros/alvo explícitos (sem depender de `useEffect` de filtros) e o card da questão expõe `data-study-id` para destaque; `EnvLoaderTest` adicionado.
- **2026-12-28 — Correção de proxy lazy no plano do dia:** `Summary` deixou de ser lido diretamente do proxy `RoadmapNode.summary` em `StudyPlanService.buildPack` (causava `LazyInitializationException: could not initialize proxy [Summary#450] - no Session`). `SummaryRepository` expõe consultas com `@EntityGraph("topic")` e `SummaryService.findInitializedById/findInitializedByTitle` recarregam o resumo em transação `readOnly` própria, sem proxies pendentes; `ContentCoverageService` usa o mesmo caminho e `ContentReadiness.isRealSummary` trata entidade detached. `StudyPlanService.today` e `refresh` permanecem sem `@Transactional` para evitar `UnexpectedRollbackException` quando transações internas capturam erro.
- **2026-12-28 — Migração SRS do flashcard:** as colunas `ease_factor`, `interval_days` e `repetitions` (`NOT NULL`) receberam defaults no banco via `columnDefinition` (`double default 2.5`, `integer default 0`), seguindo o padrão já usado em `StudyGoal`. Isso permite que `ddl-auto=update` migre tabelas `flashcard` existentes com registros sem violar `NOT NULL` (antes falhava ao copiar a tabela). Validado em cópia isolada do banco real e aplicado ao banco ativo: 599 flashcards preservados, colunas adicionadas com defaults e `/api/study-plan/today`, `/api/study-plan/refresh` e `/api/flashcards/due` sem erros.
- **Fase 1 — Segurança e env:** `.env.example` completo; `EnvLoader` preserva perfil explicitado; `ApiKeyFilter` protege `/api/**` com header `X-API-Key`.
- **Fase 2 — Deploy/Docker:** `Dockerfile` estágio único gerado; `mvn spring-boot:run` como padrão; volume `frontend/dist` para frontend estático.
- **Fase 3 — Auth:** `ApiKey only` por enquanto; auth de usuário/JWT e Flyway migrations pendentes para sprint futura.
- **A definir (decisão humana, não registrada como decidida):** provedor/custo de hospedagem definitivo, autenticação de usuários em produção (se/when needed), persistência/volumes definitivos e credenciais SMTP reais para uso de e-mail.

## Próximas Ações
- [x] L1 — Integridade de conteúdo: impedir que nós/tarefas vazios ou com placeholder genérico (`seed/generico`, resumo template CCS) sejam concluídos; marcar "em preparação".
- [x] L2 — Fluxo pós-conclusão: após concluir um nó, avançar para o próximo nó elegível no mesmo dia (resumo do concluído + opção de continuar ou encerrar o dia).
- [x] L3 — Roadmap visual integrado: mapa da posição atual, pré-requisitos, próximo passo e prontidão de conteúdo em "Hoje" e na aba "Roadmap".
- [x] L4 — QA/validação e sincronização documental (`mvn test`, `npm run build`, fluxo manual completo).
- [x] Fase 1: `.env.example` e `EnvLoader` concluídos (já realizado nesta rodada).
- [x] Fase 2: `Dockerfile` estágio único gerado; `mvn spring-boot:run` mantido como padrão; volume `frontend/dist` para frontend estático (já realizado).
- [x] Fase 3: `ApiKey only` definido; auth de usuário/JWT e Flyway migrations pendentes para sprint futura (já registrado).
- [ ] Definir provedor/custo de hospedagem definitivo — a definir.
- [ ] Definir modelo de entrega (jar único servindo `frontend/dist` vs. proxy reverso separado) — a definir.
- [ ] Definir autenticação de usuários em produção (se/when needed), persistência/volumes e timing de Flyway — a definir.
- [ ] Definir credenciais SMTP reais para uso de e-mail (App Password) — a definir.
- [ ] (Opcional) Avaliar geração assistida por LLM local com fluxo rascunho → revisão → aprovação — a definir.

## Etapa L — Conteúdo real, fluxo pós-conclusão e roadmap visual (planejado em 2026-12-22)

### Diagnóstico (estado real verificado no código)
- `ContentCoverageService.isComplete` considera completo um resumo com 8 cabeçalhos `##`, mesmo que o texto venha de `ContentTemplateProvider.GENERIC` (frases-modelo com `%s`) ou esteja vazio; `fillNodeCoverage` completa mínimos com questões/flashcards/exercícios marcados `seed`/`generico`. Resultado: cobertura "100%" sem conteúdo de fato.
- `StudyPlanService.saveTask`/`statusFor` tratam `targetCount == 0` como `DONE`; `quizAccuracyMet` retorna `true` quando `minScore <= 0` ou `target <= 0`; `updatePlanStatus` aceita `node == null` como `gateSatisfied`. Tarefas zeradas concluem o plano.
- `StudyPage.handleTaskAction('COMPLETE_NODE')`, `RoadmapView` ("Concluir") e `RoadmapService.updateNodeStatus` permitem marcar `DONE` por clique sem validar conteúdo nem critérios.
- `StudyPlanService.today` cria 1 plano por `(planDate, roadmapSlug)` e `resolvePlanNode` sempre devolve `plan.getNodeId()`; após concluir um nó, o plano segue apontando para o nó `DONE` e o próximo só aparece no dia seguinte (`LocalDate.now()`).
- `StudyTaskList` ("Hoje") não mostra posição na trilha, pré-requisitos nem próximo passo; `RoadmapView` lista nós por seção, mas `onStudyNode(slug)` não permite selecionar um nó específico no plano.

### Decisões do usuário (2026-12-22)
1. **Pós-conclusão:** ao concluir um nó, o plano do dia passa ao próximo nó elegível **no mesmo dia**, desde que ainda haja meta diária (minutos/questões/páginas); exibir resumo do que foi concluído e opção de continuar ou encerrar o dia.
2. **Conteúdo vazio/genérico:** **bloquear conclusão** e marcar nó/tarefa como "em preparação" quando não houver conteúdo real (não apenas placeholder `seed/generico` ou cabeçalhos CCS vazios).
3. **Roadmap visual:** **integrado em "Hoje"** + enriquecimento da aba "Roadmap", mostrando em que parte está e qual parte seguir depois.

### L1 — Integridade de conteúdo e bloqueio de conclusão (pré-requisito de L2 e L3)
- **Objetivo:** nenhum nó/tarefa com conteúdo ausente ou genérico pode ser contabilizado ou marcado como concluído.
- **Escopo / responsabilidades:**
  - Definir critério único de conteúdo real: resumo com seções CCS preenchidas e não provenientes de `ContentTemplateProvider.GENERIC`; questões/flashcards/exercícios sem tag `generico`/placeholder equivalente; `docsUrl` válido. Aproveitar `ContentTemplateProvider.hasCuratedContent` e as tags já existentes (sem nova entidade obrigatória).
  - Ajustar `ContentCoverageService.coverageOf`, `nodeCoverageReport` e `fillNodeCoverage`: separar contagem bruta de prontidão real (`contentStatus`: `READY` / `GENERIC` / `EMPTY` — **proposta técnica**) e não usar preenchimento genérico para atingir "100%". Não apagar dados existentes: apenas excluí-los da prontidão e listar lacunas por nó.
  - `StudyPlanService`: não converter `targetCount == 0` em `DONE`; bloquear auto-conclusão de nó/plano quando `contentStatus != READY` ou `node == null`; exigir gate de conteúdo além de `quizMet`/`hasContentTasks`.
  - Fechar atalhos de conclusão: `RoadmapService.updateNodeStatus` e a ação `COMPLETE_NODE` devem rejeitar `DONE` com motivo legível quando conteúdo ou critérios não foram atendidos (HTTP 400 via `ApiExceptionHandler`).
  - UI: badge "em preparação" + motivo no pacote do dia, no nó do roadmap e no modal; botão "Concluir" desabilitado com explicação.
- **Arquivos previstos:** `ContentCoverageService.java`, `ContentEnrichmentService.java`, `ContentTemplateProvider.java`, `StudyPlanService.java`, `RoadmapService.java`, `StudyPlanController.java`, `RoadmapController.java`, `application.properties`; `StudyTaskList.tsx`, `StudyPage.tsx`, `RoadmapView.tsx`, `styles.css`, `api.ts`; testes `ContentCoverageServiceTest.java`, `ContentCoverageFillIntegrationTest.java`, `StudyPlanServiceTest.java`, `RoadmapServiceTest.java`, `ApiExceptionHandlerTest.java`.
- **Edge cases / riscos:** bases existentes já contêm itens `seed/generico` e resumos com `<!-- ccs:v1 -->` — reclassificá-los mudará relatórios de "100%" para incompleto (esperado, mas requer comunicação); nós sem `topicId`/`summaryId`; flashcards com 0 devidos; plano legado sem `minScore`; equivalência de acentos/maiúsculas nos títulos dos nós; evitar que remover o preenchimento genérico deixe o plano sem tarefas sem aviso.
- **Critérios de aceite:** (a) nó com resumo template/questões `generico` nunca atinge `complete`/`READY` nem `DONE`; (b) `targetCount == 0` não vira tarefa `DONE` e não conclui o plano; (c) tentativa de `PUT .../status` = `DONE` em nó sem conteúdo real retorna 400 com motivo; (d) UI exibe "em preparação" e bloqueia "Concluir" com justificativa; (e) nós com conteúdo curado continuam concluíveis normalmente.
- **Validação:** testes unitários/integração novos + `mvn test`; conferência manual em 1 nó curado e 1 nó sem curadoria.

### L2 — Fluxo após concluir um nó (próximo no mesmo dia)
- **Objetivo:** substituir o bloqueio "só amanhã" por avanço guiado dentro do mesmo dia, preservando histórico do que foi concluído.
- **Escopo / responsabilidades:**
  - Após transição de nó para `DONE`, calcular próximo nó elegível (`RoadmapService.nextRecommended`) e reatribuir o plano do dia ao novo nó, gerando um novo conjunto de tarefas para ele sem apagar as tarefas do nó anterior. **Proposta técnica:** adicionar `nodeId` nullable em `StudyPlanTask` (compatível com `ddl-auto=update`) e agrupar tarefas por nó, mantendo `completedNodes` no payload do dia.
  - Respeitar metas diárias (`dailyMinutes`, `dailyQuestions`, `dailyPages`): se ainda houver meta em aberto (ou nenhum registro de foco hoje), avançar automaticamente e mostrar resumo do nó concluído + CTA "Ir para o próximo nó" / "Encerrar o dia"; se todas as metas foram atingidas, mostrar estado "dia concluído" com opção explícita de continuar mesmo assim (**detalhe de regra: proposta, confirmar com usuário se meta deve ser porta suave ou limite rígido**).
  - Registrar explicitamente "dia encerrado" quando o usuário escolher encerrar (**proposta técnica:** `POST /api/study-plan/finish-day` ou atualização do status do plano), sem concluir o nó seguinte.
  - Quando não houver próximo nó: exibir conclusão da trilha e sugestão de revisão/troca de roadmap (não tela vazia/zerada).
  - Permitir selecionar um nó elegível a partir da aba "Roadmap" (`onStudyNode(slug, nodeId)`), validando pré-requisitos e prontidão de conteúdo antes de trocar o alvo do dia.
- **Arquivos previstos:** `StudyPlanService.java`, `StudyPlanTask.java`, `StudyPlanController.java`, `RoadmapService.java`; `StudyPage.tsx`, `StudyTaskList.tsx`, `api.ts`, `styles.css`; `StudyPlanServiceTest.java`, `StudyPlanControllerTest.java`, `RoadmapServiceTest.java`.
- **Edge cases / riscos:** requisições simultâneas (`today` já é `synchronized`; avanço deve ser idempotente/transacional); não rebaixar nó `DONE`; pré-requisito não concluído; nó sem conteúdo real (L1 bloqueia avanço para ele ou o marca "em preparação"); plano de dias anteriores; mudança de `roadmapSlug` no seletor de "Hoje"; progresso percentual do dia com múltiplos grupos de tarefas (não pode confundir "100% do nó" com "100% do dia"); regressão dos 181 testes atuais.
- **Critérios de aceite:** (a) concluir nó A no dia D mantém A como `DONE` e habilita nó B no mesmo dia D, com tarefas próprias de B; (b) UI mostra "concluídos hoje", resumo de A e próximo passo B; (c) "Encerrar o dia" para no ponto atual sem concluir B; (d) ao fim da trilha, mensagem de trilha concluída; (e) recarregar a página no mesmo dia preserva o nó B e o histórico de A.
- **Validação:** testes de serviço/controller para avanço, idempotência e encerramento + `mvn test`, `npm run build`; fluxo manual "Hoje → concluir A → B no mesmo dia → encerrar → recarregar".

### L3 — Roadmap visual integrado
- **Objetivo:** responder visualmente "onde estou" e "qual o próximo passo", dentro de "Hoje" e da aba "Roadmap".
- **Escopo / responsabilidades:**
  - Componente de mapa da trilha embutido em "Hoje" (acima/ao lado do checklist), com caminho ordenado por seções e nós, marcadores de `concluído`, `atual`, `próximo`, `bloqueado por pré-requisito` e `em preparação` (L1), linha/conector de progresso e CTA direto para o nó atual ou próximo.
  - Enriquecer `RoadmapView`: destaque "você está aqui", "próximo passo", ordem/pré-requisitos legíveis e estado de prontidão do conteúdo por nó; conectar "Estudar no plano do dia" ao nó escolhido (depende de L2).
  - **Proposta técnica:** endpoint/payload único (ex.: `GET /api/roadmaps/{slug}/path` ou extensão de `/api/study-plan/today`) calculando os estados do caminho no backend para não duplicar regra de pré-requisito/prontidão no frontend.
  - Seguir `DESIGN.md` (estética CRT/terminal, sem emojis, sem overflow horizontal, colapso < 768px) e acessibilidade (estado por texto + cor, `aria-current`, navegação por teclado).
- **Arquivos previstos:** `frontend/src/components/RoadmapPath.tsx` (novo), `RoadmapView.tsx`, `StudyPage.tsx`, `components/StudyTaskList.tsx`, `api.ts`, `styles.css`; backend `RoadmapService.java`/`RoadmapController.java` ou `StudyPlanService.java` (conforme proposta escolhida); testes de controller/serviço para estados do caminho.
- **Edge cases / riscos:** trilhas com 8–10 nós e 3–4 seções; nós órfãos/sem seção; ciclos de pré-requisito (já validados em `RoadmapService.validateNoCycle`); tela pequena; nós sem conteúdo; sincronização entre "Hoje" e "Roadmap" após conclusão/avanço.
- **Critérios de aceite:** (a) em "Hoje" é possível ver a posição atual, o que já foi concluído, o próximo nó e eventual bloqueio, sem trocar de aba; (b) na aba "Roadmap" os mesmos estados aparecem de forma coerente e "Estudar no plano do dia" abre o nó elegível; (c) estados não dependem só de cor e são navegáveis por teclado; (d) layout sem overflow em desktop e mobile.
- **Validação:** `npm run build` + `mvn test`; conferência visual manual nas 5 trilhas existentes (`backend`, `frontend`, `fundamentos`, `system-design`, `engenharia-software-ia`).

### Ordem, dependências e versionamento (sugestão conforme GIT_PROTOCOL)
1. **L1** (`feature/content-integrity-gate`) — base para não concluir conteúdo vazio.
2. **L2** (`feature/same-day-node-advance`) — depende de L1.
3. **L3** (`feature/visual-roadmap-integration`) — depende de L1 e L2.
4. **L4** — validação final e atualização de `PROJECT.md` / `Projetos/StudyNotify.md` / `Dashboard.md` (se aplicável) em cada etapa, sem marcar itens como prontos antes de implementação e testes reais.
- Branch-base atual: `master`; working tree limpo no levantamento (2026-12-22). Nenhuma operação Git executada pelo Planner.

### Propostas técnicas ainda não decididas (não registrar como aprovadas)
- Representação exata de `contentStatus` (`READY`/`GENERIC`/`EMPTY` vs. booleano `contentReady`) e se `StudyPlanTask` receberá coluna `nodeId` ou agrupamento via payload.
- Regra de "meta diária" no avanço: porteiro suave (permite continuar com confirmação) vs. limite rígido; e criação de endpoint explícito para "Encerrar o dia".
- Forma de cálculo do caminho visual (endpoint dedicado vs. reuso de endpoints atuais) e destino de clique em nó não elegível.
- Política de curadoria dos nós hoje preenchidos com `generico`: manter marcados "em preparação" agora e definir depois a ordem de escrita de conteúdo real por trilha (`a definir`).