# StudyNotify — Sequência oficial 1 → 2 → 5 (Etapas M, N e O)

> Planejamento vigente aprovado pelo usuário em 2026-12-29: **1 (Etapa M) → 2 (Etapa N) → 5 (Etapa O)**.
> As seções `Etapa K` (objetivo/modelo original abaixo) e `Etapa L` (mais abaixo) são preservadas como histórico, com ressalvas datadas da auditoria de 2026-12-29.

## Status
- **Estado**: EM DESENVOLVIMENTO — **sequência oficial aprovada pelo usuário em 2026-12-29: 1 (Etapa M — conteúdo real específico por nó) → 2 (Etapa N — fechamento dos atalhos de conclusão / K4 real) → 5 (Etapa O — limpeza documental e higiene)**. M, N e O estão **planejadas, ainda não implementadas** (o Planner não altera código; execução pertence ao Coder).
- **Ressalva de auditoria (2026-12-29)**: Etapas K e L têm código integrado e testes passando (baseline: **193 testes** em `mvn test`, `npm run build` OK, `master` em `cbb5345`), mas auditoria no código e em cópia do banco real comprovou **falso positivo de prontidão/conteúdo**: os 40 nós `TOPIC` das 5 trilhas aparecem `READY`/"100%" porque `CuratedTopicAlias` grava conteúdo de 12 macro-tópicos dentro do tópico individual de cada nó e o resumo principal é um esqueleto fixo de 8 cabeçalhos CCS. Também permanecem atalhos de conclusão (`DONE` manual com `coverage.isReady()`, botão `+1` persistido com `max(source, progressCount)` e bypass `nodeAlreadyDone` no plano). As marcações históricas `[x]` de K/L abaixo registram o que foi entregue na época, mas **K1, K2, K4 e L1 só devem ser considerados plenamente válidos após M e N**.
- **Objetivo atual**: executar M → N → O na ordem, sem iniciar a etapa seguinte antes dos critérios de aceite da anterior; itens 3 (notificações/e-mail locais) e 4 (deploy/Docker/Flyway/segurança) ficam **fora da sequência atual**, mantidos apenas como pendências conhecidas `a definir`.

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
- [x] K1 - Cobertura/curadoria de conteúdo por nó: `ContentCoverageService` mede e preenche o pack (8 questões / 5 flashcards / 2 exercícios) com relatório por roadmap; `CuratedTopicAlias` liga os títulos dos nós ao catálogo curado, eliminando o conteúdo genérico (teste de seed validado). *(Ressalva 2026-12-29: o alias reutilizou macro-tópicos e não eliminou de fato o conteúdo desalinhado/esqueleto nos nós — ver Etapa M.)*
- [x] K2 - Curadoria/seed de conteúdo profundo: completar nós prioritários (fundamentos/backend) com resumo CCS profundo + questões + flashcards + exercícios + docsUrl (cobertura 100% em todas as trilhas). *(Ressalva 2026-12-29: os "100%" são falso positivo auditado; serão refeitos de forma real na Etapa M.)*
- [x] K3 - Plano do dia por roadmap: UI seleciona roadmap; `StudyPlanService` gera tarefas do pacote do nó; múltiplos exercícios/questões rastreáveis (validação manual "Hoje → nó → concluir → próximo" ok).
- [x] K4 - Conclusão por atividades: completar nó pelas atividades do dia (não só leitura); exibir progresso claro (x/y, % acerto) - gate quizMet + hasContentStatus ok. *(Ressalva 2026-12-29: restam atalhos manuais e bypass por `nodeAlreadyDone`/`progressCount` — fechamento real na Etapa N.)*
- [x] K5 - Busca avulsa unificada: `SearchController` com normalização sem acentos, `limit`/`hasMore`, `roadmapSlug` exato e `sourceUrl`; 7 testes de controller; UI com agrupamento por tipo, estados erro/vazio, anti-race e ações abrir/praticar/revisar.
- [x] K6 - QA/validação: testes service/controller, `mvn test` (181 testes na data de K6; baseline atual em 2026-12-29 é **193 testes**, 0 falhas/erros) e `npm run build` em `frontend/` passando; fluxo "Hoje → nó → concluir → próximo" validado manualmente em etapa anterior.

## Critérios de Aceite
- [x] Selecionar um roadmap em "Hoje" gera/mostra plano do dia daquele roadmap (K3, validação manual registrada).
- [x] O plano do dia mostra pacote do nó atual: resumo, questões, flashcards e exercícios com progresso (K3/K4).
- [x] Concluir as atividades requeridas marca o nó como DONE e avança o próximo recomendado (K4: gate `quizMet` + `hasContentTasks`). *(Ressalva 2026-12-29: conclusão exclusivamente por atividades reais ainda não vale para todos os caminhos — ver Etapa N.)*
- [x] Cada nó TOPIC dos roadmaps prioritários atinge metas mínimas de conteúdo (summary CCS + questões + flashcards + exercícios + docsUrl; cobertura 100% nas trilhas). *(Ressalva 2026-12-29: cobertura "100%" era falso positivo por alias macro + resumo esqueleto — critério real passa a ser o da Etapa M.)*
- [x] Busca global encontra conteúdo avulso por tipo (incluindo questões/exercícios/flashcards) e permite abrir/praticar (K5, 7 testes de controller).
- [x] `mvn test` (181 testes na data de K6; baseline em 2026-12-29: **193 testes**) e `npm run build` passam; sem regressão no fluxo atual.

## Decisões Registradas
- 70% de acerto mínimo no quiz para concluir o nó (configurável via `studynotify.study-plan.min-quiz-score:70`).
- Prática avulsa conta para progresso do dia quando o tópico coincide com o nó do plano (default adotado).
- Defaults de cobertura por nó: 8 questões / 5 flashcards / 2 exercícios.
- K1 (histórico; **substituída em 2026-12-29 como mecanismo de prontidão/seed de nó**, ver decisões de 2026-12-29 abaixo): `CuratedTopicAlias` mapeia títulos específicos dos nós (ex.: "HTTP, DNS e redes") para as chaves macro do catálogo curado — sem novas entidades, migrations ou libs.
- Busca: `limit` configurável (default 15, máximo 50), `hasMore` por grupo, `roadmapSlug` comparado com `equalsIgnoreCase`, e `sourceUrl` exposto nos resumos.
- Robustez: parâmetros/JSON inválidos retornam 400; comparação da API key em tempo constante e filtro usa `getServletPath()` (funciona sob context-path); conclusão de exercício preserva `note/url` quando omissos.
- Deploy/config: console H2 desligado por padrão (`dev` habilita); Actuator em produção expõe apenas `health,info`; CORS padrão vazio em produção (= same-origin); `.env.example` documentado e `.env` fora do Git.
- Pós-review (2026-12-21): `EnvLoader` não sobrescreve `spring.profiles.active` definido explicitamente; "Praticar" na busca carrega o quiz com filtros/alvo explícitos (sem depender de `useEffect` de filtros) e o card da questão expõe `data-study-id` para destaque; `EnvLoaderTest` adicionado.
- **2026-12-28 — Correção de proxy lazy no plano do dia:** `Summary` deixou de ser lido diretamente do proxy `RoadmapNode.summary` em `StudyPlanService.buildPack` (causava `LazyInitializationException: could not initialize proxy [Summary#450] - no Session`). `SummaryRepository` expõe consultas com `@EntityGraph("topic")` e `SummaryService.findInitializedById/findInitializedByTitle` recarregam o resumo em transação `readOnly` própria, sem proxies pendentes; `ContentCoverageService` usa o mesmo caminho e `ContentReadiness.isRealSummary` trata entidade detached. `StudyPlanService.today` e `refresh` permanecem sem `@Transactional` para evitar `UnexpectedRollbackException` quando transações internas capturam erro.
- **2026-12-28 — Migração SRS do flashcard:** as colunas `ease_factor`, `interval_days` e `repetitions` (`NOT NULL`) receberam defaults no banco via `columnDefinition` (`double default 2.5`, `integer default 0`), seguindo o padrão já usado em `StudyGoal`. Isso permite que `ddl-auto=update` migre tabelas `flashcard` existentes com registros sem violar `NOT NULL` (antes falhava ao copiar a tabela). Validado em cópia isolada do banco real e aplicado ao banco ativo: 599 flashcards preservados, colunas adicionadas com defaults e `/api/study-plan/today`, `/api/study-plan/refresh` e `/api/flashcards/due` sem erros.
- **Fase 1 — Segurança e env:** `.env.example` completo; `EnvLoader` preserva perfil explicitado; `ApiKeyFilter` protege `/api/**` com header `X-API-Key`.
- **Fase 2 — Deploy/Docker:** `Dockerfile` estágio único gerado; `mvn spring-boot:run` como padrão; volume `frontend/dist` para frontend estático.
- **Fase 3 — Auth:** `ApiKey only` por enquanto; auth de usuário/JWT e Flyway migrations pendentes para sprint futura.
- **2026-12-29 — Sequência oficial de realização (decisão explícita do usuário):** executar os itens **1 → 2 → 5** da auditoria nesta ordem estrita: **1 = Etapa M** (conteúdo real específico por nó), **2 = Etapa N** (fechar atalhos de conclusão / K4 real), **5 = Etapa O** (limpeza documental e higiene do repositório). Os itens **3** (notificações/e-mail locais) e **4** (deploy/Docker/Flyway/segurança) **não** entram nesta sequência e não devem ser priorizados sem nova decisão humana.
- **2026-12-29 — Escopo de conclusão do item 1 (confirmado com o usuário):** Etapa M só termina (e libera o início da N) quando **todos os 40 nós `TOPIC` das 5 trilhas** (`backend` 10, `frontend` 8, `fundamentos` 7, `system-design` 8, `engenharia-software-ia` 7) tiverem pacote específico real e passarem no gate corrigido. Os 16 nós legados de `roadmap-geral` são **mantidos como legado "em preparação"**, sem apagar dados e sem inventar curadoria (destino definitivo `a definir`).
- **2026-12-29 — Origem do conteúdo da Etapa M (confirmado com o usuário):** **catálogo versionado em código/recursos do projeto, sem depender de LLM** (determinístico, testável offline). LLM local continua opcional e `a definir` (`LLM_ENABLED=false` permanece como está).
- **2026-12-29 — Substituição da regra K1 de alias (decisão de direção; implementação pendente na M1):** `CuratedTopicAlias` deixa de ser usado para certificar que um tópico de nó específico é "curado" ou para semear `FACTS`/`DRILLS`/`CURATED` de macro dentro do `topicId` de um nó com título específico. O alias só pode continuar servindo para **identificar o macro de origem de itens já plantados** na reconciliação não destrutiva (M3), preservando os 12 tópicos macro exatos.
- **A definir (decisão humana, não registrada como decidida):** provedor/custo de hospedagem definitivo, modelo de entrega, autenticação de usuários em produção (se/when needed), persistência/volumes definitivos, timing de Flyway, credenciais SMTP reais para uso de e-mail, LLM local opcional, correções funcionais de notificações locais (item 3) e destino definitivo de `roadmap-geral`.

## Próximas Ações

### Sequência aprovada 1 → 2 → 5 (única prioridade de implementação agora)
- [ ] **1. Etapa M — Conteúdo real específico por nó** (40 nós `TOPIC` das 5 trilhas; catálogo versionado sem LLM; gate e reconciliação sem poluição macro de startup; `roadmap-geral` legado preservado "em preparação") — **planejada, próxima a implementar pelo Coder (começar por M1)**. Plano completo em `## Etapa M`.
- [ ] **2. Etapa N — Fechar atalhos de conclusão / K4 real** (`DONE` manual bloqueado; progresso exclusivamente por fontes reais, sem `+1` fabricado nem `max(source, progressCount)`; sem bypass `nodeAlreadyDone`; avanço e `TRAIL_COMPLETE` coerentes com nós prontos/restantes) — **depende da conclusão validada de M**. Plano completo em `## Etapa N`.
- [ ] **5. Etapa O — Limpeza documental e higiene** (`README.md` alinhado ao comportamento real e a M/N; `.env.example` em UTF-8 limpo e com `NOTIFICATION_TIME`; remoção de `temp_notice.md` e `tmp.txt` do Git) — **depende da conclusão validada de N**. Plano completo em `## Etapa O`.

### Registro histórico de entregas anteriores (não reabrir sem item acima correspondente)
- [x] L1 — Integridade de conteúdo: impedir que nós/tarefas vazios ou com placeholder genérico (`seed/generico`, resumo template CCS) sejam concluídos; marcar "em preparação". *(Ressalva 2026-12-29: `ContentReadiness` deixou passar esqueleto fixo e macro via alias — fechamento real na Etapa M.)*
- [x] L2 — Fluxo pós-conclusão: após concluir um nó, avançar para o próximo nó elegível no mesmo dia (resumo do concluído + opção de continuar ou encerrar o dia). *(Ajustes de borda quando só restam nós em preparação serão feitos na Etapa N.)*
- [x] L3 — Roadmap visual integrado: mapa da posição atual, pré-requisitos, próximo passo e prontidão de conteúdo em "Hoje" e na aba "Roadmap".
- [x] L4 — QA/validação e sincronização documental (`mvn test`, `npm run build`, fluxo manual completo). *(Ressalva 2026-12-29: a validação da época não detectou o falso positivo de conteúdo — nova validação obrigatória nas Etapas M e N.)*
- [x] Fase 1: `.env.example` e `EnvLoader` concluídos (já realizado nesta rodada). *(Ressalva 2026-12-29: `.env.example` tem caracteres `U+FFFD` corrompidos e variáveis de notificação desalinhadas — higiene prevista na Etapa O, sem alterar comportamento de notificação.)*
- [x] Fase 2: `Dockerfile` estágio único gerado; `mvn spring-boot:run` mantido como padrão; volume `frontend/dist` para frontend estático (já realizado). *(Ressalva 2026-12-29: `ENTRYPOINT` do `Dockerfile` aponta para `/app.jar` enquanto `COPY` grava em `/app/app.jar` — defeito real, mas correção pertence ao item 4, **fora da sequência atual**.)*
- [x] Fase 3: `ApiKey only` definido; auth de usuário/JWT e Flyway migrations pendentes para sprint futura (já registrado).

### Decisões humanas `a definir` (preservadas; não são etapas de código imediatas)
- [ ] Definir provedor/custo de hospedagem definitivo — a definir.
- [ ] Definir modelo de entrega (jar único servindo `frontend/dist` vs. proxy reverso separado) — a definir.
- [ ] Definir autenticação de usuários em produção (se/when needed), persistência/volumes e timing de Flyway — a definir.
- [ ] Definir credenciais SMTP reais para uso de e-mail (App Password) — a definir.
- [ ] (Opcional) Avaliar geração assistida por LLM local com fluxo rascunho → revisão → aprovação — a definir (não usado na Etapa M).
- [ ] Revisar manualmente se nós já `DONE` no banco por conclusão antiga/atalho (hoje `"HTTP, DNS e redes"` em `backend`, único `DONE` entre os 40) devem ser reabertos para refazer com conteúdo real — **a definir** (default da Etapa M: preservar `status` e `completedAt` históricos, sem rebaixar automaticamente).
- [ ] Definir destino definitivo dos 16 nós legados de `roadmap-geral` — **a definir** (default aprovado para M: manter sem apagar como legado "em preparação").

### Achados da auditoria fora da sequência 1 → 2 → 5 (não implementar agora; apenas registrados como `a definir`)
- [ ] **Item 3 — Notificações e e-mail locais (correções funcionais)** — a definir, **fora da sequência atual**. Fatos verificados no código em 2026-12-29 (corrige descrição inicial da auditoria quanto a "ausência de scheduler"):
  - `NotificationService.scheduledCheck()` **possui** `@Scheduled(cron = "0 * * * * *")` (verifica a cada minuto) e dispara quando `notificationTime` global (`studynotify.notification.time`) ou o horário de um `ChecklistItem` com `notificationEnabled=true` coincide com o minuto atual e não há notificação ativa (`NotificationService.java:99-120`).
  - Porém `studynotify.notification.interval-ms` (`NOTIFICATION_INTERVAL_MS`, em `application.properties:23`) **não é lido** para intervalo de envio: `tick()` não tem nenhum chamador em `src/main` (só em `NotificationServiceTest.java:36,47`).
  - Config global de horário (`setNotificationTime`, chamada por `NotificationConfigController:43` e `NotificationController:61`) e toggles de notificação/e-mail (`setNotificationsEnabled`/`setEmailEnabled`, chamados por `EmailConfigController:31`) alteram apenas campos em memória (`notificationTime` é `volatile LocalTime`); só o horário **por item** de checklist é persistido (`ChecklistItem.notificationTime`). Definir se devem persistir — **a definir**.
  - Link do e-mail hardcoded `http://localhost:8080` em `NotificationService.java:148` — inadequado para acesso fora da própria máquina; base URL pública depende de hospedagem `a definir`. Sem agendamento externo com PC desligado (já coberto pelo item de hospedagem `a definir`).
- [ ] **Item 4 — Deploy/Docker/Flyway/segurança (correções estruturais)** — a definir, **fora da sequência atual**. Fatos verificados em 2026-12-29:
  - `Dockerfile`: `WORKDIR /app` + `COPY target/StudyNotify-1.0-SNAPSHOT.jar app.jar` (linhas 12 e 16) grava em `/app/app.jar`, mas `ENTRYPOINT ["java","-jar","/app.jar"]` (linha 19) lê `/app.jar` da raiz. Além disso o estágio único JRE exige `mvn clean package` prévio no host e não embute `frontend/dist` na imagem (depende de volume em `./frontend/dist`).
  - Flyway desabilitado em `application.properties:20`, `application-dev.properties:8` e `application-prod.properties:12` (`ddl-auto=update` inclusive em `prod`); `src/main/resources/db/migration` não existe (nenhuma migration versionada).
  - API key opcional e vazia por padrão (`STUDYNOTIFY_API_KEY=` em `.env.example` → `/api/**` desprotegido fora CORS/same-origin quando exposta em rede); modelo de autenticação real segue `a definir` acima.

## Etapa M — Conteúdo real específico por nó (item 1 da auditoria; planejada em 2026-12-29)

> **Prioridade:** primeira (e única) etapa de implementação até cumprir os critérios de aceite abaixo. Execução pertence ao **Coder**; o Planner não altera código.
> **Regra de conclusão:** M só termina com os **40 nós `TOPIC` das 5 trilhas** (`backend` 10, `frontend` 8, `fundamentos` 7, `system-design` 8, `engenharia-software-ia` 7) com pacote específico real e `contentStatus == READY` no gate corrigido. Os 16 nós de `roadmap-geral` permanecem legado "em preparação" (sem apagar dados, sem inventar curadoria; destino definitivo `a definir`). **M é pré-requisito rígido de N.**

### Objetivo
Fazer `contentStatus == READY` significar, de fato, pacote específico e substancial daquele nó — sem esqueleto fixo, sem itens de macro-tópicos emprestados via alias, sem repoluição em restart/curadoria — cobrindo os 40 nós com **catálogo versionado sem LLM**, sem apagar dados/histórico do usuário.

### Escopo incluído / excluído
- **Incluído:** corrigir o gate de prontidão (resumo e itens); cortar o alias macro em `ContentTemplateProvider`/`CuratedContentSeedService`; impedir seeds/enrich de plantarem macro ou genérico em tópicos de nó (boot e endpoints admin); catálogo versionado específico dos 40 nós + seed idempotente; reconciliar de forma não destrutiva os itens macro já plantados nos `topicId` dos nós; filtrar itens do pacote do plano (`pick*`/`buildPack`/`ensureTasks`) para considerar somente itens reais específicos do nó; testes + validação em cópia do H2 real.
- **Excluído:** geração por LLM (`LLM_ENABLED=false` permanece); curadoria dos 16 nós de `roadmap-geral`; apagar registros existentes (`Question`/`Flashcard`/`Exercise`/`Summary`, `QuestionAttempt`, `ExerciseCompletion`, SRS de `Flashcard`); rebaixar automaticamente nó já `DONE`; fechar os atalhos de conclusão (`+1`, `DONE` manual, `nodeAlreadyDone`, `progressCount` persistido, `TRAIL_COMPLETE` falso) — **isso é Etapa N**; correções de notificações (item 3) e Docker/Flyway/auth (item 4).

### Diagnóstico verificado no código (2026-12-29)
- **Esqueleto passa como "resumo real":** `RoadmapSeedService.buildSummaryContent` (215–231) cria os 8 cabeçalhos CCS com frases fixas ("- O que e e por que importa.", "Aprofunde lendo a documentacao oficial e experimentando um exemplo pequeno.", "- Consigo explicar o conceito com minhas palavras.", etc.). `ContentReadiness.isRealSummaryContent` (39–42) = `ContentCoverageService.isComplete` && `!ContentTemplateProvider.hasGenericCcsSections`; `hasGenericCcsSections` (208–233) só reconhece os padrões de `ContentTemplateProvider.GENERIC` — o esqueleto não casa → aceito como real.
- **`enrichSummary` não substitui o esqueleto:** `ContentEnrichmentService.enrichSummary` (26–61) só adiciona cabeçalhos `## ` ausentes (`missingSectionHeaders`); como o esqueleto já tem os 8, o corpo não é trocado (apenas link de sub-resumo/`<!-- ccs:v1 -->`).
- **Alias macro:** `ContentTemplateProvider.curatedFor` (258–262) resolve o título do nó via `CuratedTopicAlias.resolve` (40 títulos → 12 chaves macro); `hasCuratedContent` (181–183) e `isCuratedTopic` (186–188) ficam `true` para os nós.
- **Itens macro plantados no `topicId` do nó:** `CuratedContentSeedService.seedTopic` (256–317) resolve alias (258), planta `FACTS` como questão (`text=fact[1]`, opções via `buildOptions` 319–332 — distratores são respostas corretas de outras questões —, `explanation=fact[2]`) e flashcard (`front=fact[1]`, `back=fact[2]`), `DRILLS` como exercício; tags `List.of(fact[0], "curado", "seed")`, sem `generico` → `ContentReadiness.isRealQuestion/Flashcard/Exercise` (44–54) contam tudo como real.
- **Repoluição a cada boot:** `StudyContentSeedService.seedOnStartup` (39–43) e `ComprehensiveContentSeedService.seedOnStartup` (567–571) iteram **todos** os tópicos e chamam `seedTopic(t)`. `StudyContentSeedService.seedTopic` (81–101) tem `switch` macro (default vazio) mas **sempre** executa `seedReading` (366–372: cria 4 resumos genéricos "Guia de estudo - ", "Exemplos praticos - ", "Referencias e aprofundamento - ", "Checklist de leitura - ") + `curatedContentSeedService.seedTopic(t)`. `ComprehensiveContentSeedService.seedTopic` (583–594) cria "Conteudo Abrangente - " quando `CONTENT` tem a chave e também chama `curatedContentSeedService.seedTopic(t)`.
- **Endpoints admin também poluem:** `ContentSeedController` (`/api/content/seed`, `/seed/{topicId}`, `/seed-comprehensive`, `/seed-comprehensive/{topicId}`, `/ingest-all`); `ContentController` (`/coverage/fill` → `ContentCoverageService.fillNodeCoverage` 259–334 chama `enrichSummary`/`curatedContentSeedService.seedTopic` nas linhas 295–314); `RoadmapCurationService.curateMissingSummaries` (84–120) e `curateAll` (44) expostos em `RoadmapController` (`POST /{slug}/curate`, `/curate-all`).
- **Cobertura sem filtro de especificidade:** `ContentCoverageService.coverageOf` (165–192) usa `resolveSummary(node)` e conta `ContentReadiness::isRealQuestion/Flashcard/Exercise` sem excluir assinatura macro nem duplicatas; `ContentReadiness.status` (68–73) considera `hasDocsUrl` como `hasAnyReal` (os 40 nós têm `docsUrl` preenchido via `RoadmapSeedService`).
- **Caso especial verificado:** `"Testes automatizados"` é ao mesmo tempo chave macro (`TopicService.seed()` linha 81, `CuratedContentSeedService` linha 83, `ContentTemplateProvider` linha 94, `StudyContentSeedService` linha 90) **e** nó `TOPIC` de `backend` (`RoadmapSeedService` linha 268). `TopicService.ensureTopic` (91–98) casa por `equalsIgnoreCase` e reaproveita o tópico existente → esse nó **compartilha o mesmo `Topic`** com o macro. Os outros 39 nós têm `Topic` exclusivo.
- **Pequenos defeitos de seed:** `RoadmapSeedService` linha 279 tem mojibake (`"Estado local/global, cache de dados e invalidaÃ§Ã£o."`) e linha 292 tem `"tempo/espaaco"` (corrigir em M1; o texto persistido em descrições/resumos também deve sair na N quando o resumo esqueleto for substituído).

### Regra única de "conteúdo real específico do nó" (proposta técnica; nomes a definir pelo Coder)
- Criar utilitários compartilhados (sugestão: `MacroTopics` e `MacroSeedSignatures` em `org.example.service`):
  - `MacroTopics.NAMES`: conjunto imutável com os **12 nomes exatos** de `TopicService.seed()` (linhas 70–83): `"Java"`, `"Spring Boot"`, `"Estrutura de Dados"`, `"Arquitetura"`, `"Fundamentos de computação, redes e internet"`, `"Linguagem de programação e estrutura de código"`, `"Bancos de dados e armazenamento"`, `"Construção de APIs e comunicação entre serviços"`, `"Autenticação, autorização e segurança"`, `"Testes automatizados"`, `"Arquitetura de software e sistemas distribuídos"`, `"DevOps, nuvem e observabilidade"`.
  - `MacroSeedSignatures`: conjunto determinístico dos textos/títulos/frentes plantados pelos seeds macro (`CuratedContentSeedService`: todos os `fact[1]`, `fact[2]` e `drill[0]` de `FACTS`/`DRILLS`; `StudyContentSeedService`/`ComprehensiveContentSeedService`: textos/títulos dos 12 tópicos macro). **Fonte única** usada por: (i) gate para não atribuir item macro ao nó; (ii) reconciliação M3 para identificar exatamente o que foi plantado por engano; (iii) testes do catálogo M2 para proibir colisão.
- **Predicado de item real específico do nó** (sugestão: overloads em `ContentReadiness`, ex.: `isRealNodeQuestion(q, topicId)` etc.): `!hasGenericTag(tags)` && `!MacroSeedSignatures.matches*(item)` && `item.topic != null && topicId.equals(item.topic.id)` && campo textual não vazio. Em `coverageOf`, contar ainda **textos distintos normalizados** (evita 8 cópias do mesmo enunciado). **Importante:** não rejeitar item só por ter tag `"seed"`/`"curado"` (itens criados manualmente pelo usuário ou fixtures como `EtapaLFlowIntegrationTest.makeReady` 139–158 usam essas tags sem assinatura macro e devem continuar válidos); a marca `node-pack` do catálogo M2 é proveniência positiva, não condição exclusiva.
- **Resumo principal real do nó** (`ContentReadiness.isRealSummaryContent` + overload com título do nó; usado tanto em `coverageOf` quanto em `StudyPlanService.buildPack` linha 884 para `pack.summaryComplete` não divergir de `coverage.summaryComplete()`):
  1. Mantém `ContentCoverageService.isComplete` (8 cabeçalhos CCS) e `!hasGenericCcsSections` (sem seções `##` extras fora de `CCS_SECTIONS`, sem corpo vazio/GENERIC). Resumos do catálogo devem usar **exatamente** os 8 títulos canônicos de `CCS_SECTIONS` (`Visao geral`, `Conceitos-chave`, `Funcionamento interno`, `Exemplo pratico`, `Boas praticas`, `Erros comuns`, `Pontos-chave de revisao`, `Referencias`); `###` interno é permitido.
  2. Rejeita explicitamente o esqueleto de `RoadmapSeedService.buildSummaryContent` (215–231) por frases-chave fixas ("O que e e por que importa.", "Aprofunde lendo a documentacao oficial e experimentando um exemplo pequeno.", "Reproduza o conceito em um projeto pequeno.", "Consigo explicar o conceito com minhas palavras.", "Comece simples e evolua.", "Ignorar requisitos e copiar solucoes.", etc.).
  3. **Piso de substância (proposta a calibrar em testes — não é decisão aprovada):** cada uma das 8 seções com corpo útil >= ~200 caracteres (removendo comentários HTML/markdown vazio) e total >= ~2500; `Visao geral` não pode ser só a `description` curta do nó.
  4. Rejeita corpo copiado do texto macro de `ContentTemplateProvider.CURATED` (sugestão: `ContentTemplateProvider.isMacroCuratedSection(section, body)` — cobre o nó `"Testes automatizados"` e resumos que tenham recebido texto macro).
- Ajustar `ContentReadiness.status` (68–73): `hasDocsUrl` sozinho **não** deve classificar `hasAnyReal` (nó só com `docsUrl` + esqueleto/macro fica `GENERIC`/`EMPTY` — na UI já ambos aparecem como "em preparação": `StudyTaskList.tsx:201–202,215–227`, `RoadmapView.tsx:193,344`, `RoadmapPath.tsx:171`).

### Subetapas (ordem oficial: **M1 → M3 → M2 (lotes) → M4**)

#### M1 — Gate real e corte de poluição (branch sugerida `fix/node-content-gate`, base `master`)
- Criar `MacroTopics`/`MacroSeedSignatures` e os predicados em `ContentReadiness`.
- `ContentTemplateProvider.curatedFor` (258–262): **remover** `CuratedTopicAlias.resolve`; consultar apenas `CURATED_BY_KEY.get(normalizeKey(topicName))`. Manter `sectionText`/fallback `GENERIC` intactos (`ContentTemplateProviderTest.unknownTopic_fallsBackToGenericTemplate` continua válido; "Java"/"Spring Boot"/"Autenticação, autorização e segurança" seguem curados como macro).
- `CuratedContentSeedService.seedTopic` (256): remover alias; se `!MacroTopics.isMacroName(topic.getName())` retornar `0`. `CuratedTopicAlias` fica apenas para uso histórico/reconhecimento em M3 (depois depreciar/remover — proposta).
- `StudyContentSeedService.seedTopic` (81–101) e `ComprehensiveContentSeedService.seedTopic` (583–594) (+ `seedAll`/`seedOnStartup`): só atuar em tópicos cujo nome exato esteja em `MacroTopics.NAMES` (mantendo a criação idempotente dos 12 macro tópicos no boot, mas nunca mais `seedReading`/`Conteudo Abrangente`/`curatedContentSeedService.seedTopic` em tópicos de nó).
- `ContentEnrichmentService.enrichSummary` (26–61): se `!templateProvider.hasCuratedContent(topicName)` (após M1, `false` para os 39 títulos de nó), retornar o summary sem alterar (nunca anexar seções `GENERIC`/links macro em tópico de nó).
- `ContentCoverageService.fillNodeCoverage` (259–334): remover `enrichmentService.enrichSummary` (295–299) e `curatedContentSeedService.seedTopic` (308–314) para tópicos de nó; na M1 apenas garante vínculo `node.topic`/`node.summary`, preenche `docsUrl` a partir de `summary.sourceUrl` (301–306) e relata lacunas reais (`nodesComplete=0` até M2; contadores de criados reais = 0). (Em M2 passa a aplicar só o pacote versionado do nó.)
- `RoadmapCurationService.curateMissingSummaries` (84–120): não chamar `enrichSummary` em resumo de nó sem curadoria (apenas relatar, ou delegar ao catálogo em M2).
- `StudyPlanService`: `pickQuestions` (962–979), `pickFlashcards` (980–996), `pickExercises` (998–1014), `buildPack` (878–910) e `ensureTasks` (368/375/383) consideram **somente itens reais específicos do nó** (predicado acima) — inclusive filtrando `findDueByTopic` de flashcards e itens macro no tópico compartilhado `"Testes automatizados"`. **Não** alterar ainda regras de conclusão/atalhos (N).
- Corrigir `RoadmapSeedService` linhas 279 (`invalidaÃ§Ã£o` → `invalidacao`, padrão ASCII do arquivo) e 292 (`espaaco` → `espaco`).
- Endpoints admin de seed/enrich continuam existindo para os 12 macro; sobre tópico de nó, efeito natural dos guards é não criar macro/GENERIC (relatório pode indicar `0`/ignorado).
- **Efeito esperado a comunicar:** após M1 a cobertura cai de falso 100% para `GENERIC`/`EMPTY` ("em preparação") nos 40 nós; nenhum dado é apagado; nenhum nó pode ser validado/concluído até M2. Atualizar apenas asserções de testes que codificavam o falso positivo (`ContentCoverageFillIntegrationTest`, `RoadmapSeedService*Test`, `EtapaLFlowIntegrationTest`, `ContentCoverageServiceTest` — preservando a intenção de cobertura).

#### M3 — Reconciliação não destrutiva dos itens macro nos tópicos de nó (branch sugerida `chore/node-content-reconcile`, após M1 integrada)
- Novo serviço idempotente (sugestão: `NodeTopicReconcileService`) que percorre tópicos **que não são macro** (`!MacroTopics.isMacroName(topic.getName())` e `topicId` diferente dos 12 tópicos macro — **nunca** toca no `Topic` compartilhado `"Testes automatizados"`):
  - Para cada `Question`/`Flashcard`/`Exercise` do tópico cujo texto/frente/título normalizado case com `MacroSeedSignatures` e não tenha `node-pack`: determina o `Topic` macro de origem (do `entry` de `FACTS`/`DRILLS`/seed correspondente) e **reaponta `item.setTopic(macroTopic)`** — nunca deleta linhas; `QuestionAttempt`, `ExerciseCompletion` e os campos SRS/`lastReviewedAt` do `Flashcard` ficam intactos.
  - **Colisão de unique** (`uk_question_topic_text (topic_id, text)`, `uk_flashcard_topic_front (topic_id, front)`): **pré-checar** se já existe item com mesmo texto/frente no `Topic` macro destino; se existir, `item.setTopic(null)` (avulso, sem apagar nem violar constraint). **Não** capturar `DataIntegrityViolationException` dentro da transação maior (marcaria rollback-only → `UnexpectedRollbackException`); se usar transação por item (`REQUIRES_NEW`), registrar e seguir. `Exercise` não tem unique de título.
  - Resumos auxiliares genéricos já criados (`"Guia de estudo - ..."`, `"Exemplos praticos - ..."`, `"Referencias e aprofundamento - ..."`, `"Checklist de leitura - ..."`, `"Conteudo Abrangente - ..."` em tópicos de nó): **não apagar** em M (fora do gate, pois o gate usa `node.summary`); apenas reportar contagem.
- Gatilho: `ApplicationRunner`/`@EventListener(ApplicationReadyEvent.class)` (garante execução após `TopicService.seed()`/`RoadmapSeedService`; evitar `@PostConstruct` solto), idempotente (2º boot = 0 mudanças). **Opcional (proposta):** endpoint manual `POST /api/content/reconcile-node-topics` com relatório (`scanned`, `movedQuestions`, `detachedQuestions`, `movedFlashcards`, `detachedFlashcards`, `movedExercises`, `skippedMacroTopics`).
- **Segurança operacional obrigatória (Coder/humano):** backup do `data/studynotify.mv.db` (+ `trace.db` se existir) e validação prévia em **cópia isolada** do H2 (copiar `.mv.db` para diretório temp, apontar `spring.datasource.url` para a cópia, executar, conferir relatório e contagens) **antes** de rodar no banco real.
- **Efeito colateral esperado a comunicar:** tentativas do dia feitas em questões macro plantadas nos tópicos de nó deixam de contar para o nó (permanecem no histórico e `QuestionAttempt` preservado; `countSince` global continua contando); itens movidos passam a aparecer no tópico macro de origem; `countByTopicId` do nó cai. Rodar **antes da M2** limpa os `topicId` dos nós antes de popular pacotes específicos.

#### M2 — Catálogo versionado específico dos 40 nós + seed idempotente (branches por lote sugeridas: `feature/node-content-catalog-backend`, `...-fundamentos`, `...-frontend`, `...-system-design`, `...-engenharia-software-ia`, cada uma a partir de `master` atualizada após a anterior)
- **Formato do catálogo (proposta técnica — a definir pelo Coder):** classes Java ou recursos YAML/JSON versionados em `src/main/resources/content/nodes/`; requisitos: determinístico, offline, legível/revisável, sem LLM e sem dependência de rede.
- **Pacote mínimo por nó (para cada um dos 40 títulos exatos de `RoadmapSeedService` linhas 257–319):**
  - 1 resumo principal específico com **exatamente** os 8 cabeçalhos canônicos de `CCS_SECTIONS` (`###` interno permitido; sem `##` extra), conteúdo técnico substancial em todas as seções (conceitos, funcionamento, exemplo real de código/SQL/config quando couber, boas práticas, erros/armadilhas específicas, revisão, referências oficiais) — acima do piso de substância do gate.
  - >= 8 questões específicas do nó: enunciado único, 4 opções plausíveis e distintas (sem placeholder), `correctIndex` válido, explicação real; **proibido usar como distrator a resposta correta de outra questão** (defeito de `buildOptions` 319–332) e proibido colidir com enunciados de `MacroSeedSignatures` ou de outro nó; respeitar limites do modelo (`text` <= 2000 chars, `option_text` <= 500 chars — conferir em `Question`/`QuestionOption`).
  - >= 5 flashcards específicos do nó (frente única, verso completo).
  - >= 2 exercícios específicos do nó (1 guiado + 1 aplicação) com título único, enunciado, `starterCode`/`solution`/`difficulty`/`category`/`tags`.
  - `docsUrl` oficial já preenchido nos 40 nós por `RoadmapSeedService` (manter não vazio).
  - Proveniência: tag `node-pack` (constante sugerida `ContentReadiness.TAG_NODE_PACK = "node-pack"`) além de tags temáticas/dificuldade; nunca `generico`.
- **Seed idempotente próprio (proposta: `NodeContentCatalogService`/`NodeContentPackSeeder`), via `ApplicationRunner`/`ApplicationReadyEvent` (após `RoadmapSeedService`):**
  - Localiza/cria o `Topic` do nó (`topicService.ensureTopic`), garante `node.docsUrl`; para o resumo principal (`node.summary`/`resolveSummary`), grava o resumo do catálogo **somente** se ausente, for o esqueleto reconhecido de `RoadmapSeedService.buildSummaryContent`, ou tiver sido gerado antes pelo próprio catálogo (marcador/versão). Se houver resumo com conteúdo substancial não reconhecido (texto humano), **não sobrescrever** — preservar e reportar no log/relatório (no banco real auditado os 40 são esqueleto, então todos devem ser substituídos; se algum não for, expor decisão humana).
  - Insere questões/flashcards/exercícios ausentes (comparação normalizada por texto/frente/título no tópico; 2º boot não duplica; nunca editar/apagar itens existentes do usuário).
  - `fillNodeCoverage` e `curateMissingSummaries` passam a acionar esse seeder para nós com pacote de catálogo, retornando contagens reais criadas.
  - Relatório por nó/trilha (criados/existentes/ignorados) e teste de catálogo que valida os 40 pacotes (estrutura CCS, piso de substância, contagens, 4 opções válidas/distintas, explicação, zero colisão macro/cruzada, `docsUrl`).
- **Lotes e ordem:** `backend` (10 — primeiro, pois `STUDY_GOAL` atual é `backend`: `dailyMinutes=60`, `dailyQuestions=10`, `dailyPages=6`, `dailyExercises=1`) → `fundamentos` (7) → `frontend` (8) → `system-design` (8) → `engenharia-software-ia` (7). Cada lote: `mvn test` completo verde + `npm run build` antes de integrar; **M só é declarada concluída com 40/40**.
- **Checkpoint M2 (acompanhar aqui):** `[ ] backend (0/10)` · `[ ] fundamentos (0/7)` · `[ ] frontend (0/8)` · `[ ] system-design (0/8)` · `[ ] engenharia-software-ia (0/7)` · `[ ] roadmap-geral (16 legados mantidos em preparação)`.

#### M4 — Testes, validação em H2 e fechamento documental (sem branch própria obrigatória; testes nas branches M1/M3/M2 ou branch `test/node-content-gate-e2e` se o Coder preferir)
- Testes obrigatórios: (a) gate rejeita esqueleto, texto macro, `generico` e duplicatas e aceita pacote real; (b) anti-repoluição — simular dois boots/`seedAll` e garantir 0 macro/GENERIC/"Guia de estudo"/"Conteudo Abrangente" em tópicos de nó; `enrichSummary` no-op em nó; (c) reconciliação M3 idempotente e não destrutiva (incluindo colisão unique → `topic=null`; contagem de linhas antes/depois preservada); (d) catálogo M2 completo dos 40 (teste de integridade do catálogo independente de banco + cobertura `READY` real em contexto Spring com catálogo carregado); (e) `EtapaLFlowIntegrationTest.makeReady` (139–158) e demais testes alinhados ao gate novo; (f) `mvn test` (baseline 193; registrar nova contagem) e `npm run build`.
- Validação manual/API (Coder, com backup + cópia do H2 real): `GET /api/content/coverage/nodes` antes/depois (falso 100% → `GENERIC`/`EMPTY` → 40/40 `READY` reais após M2); `GET /api/study-plan/today?slug=backend` (`pack.ready=false` antes de M2; `true` após lote `backend`); dois restarts seguidos sem repoluição.
- Fechamento documental: **Planner** atualiza `PROJECT.md` (checkpoint + status), `Projetos/StudyNotify.md` e `Dashboard.md` **somente após evidência de M4 aprovada** (40/40).

### Arquivos e responsabilidades (Etapa M — execução por **Coder**)
- **Criar (proposta):** `MacroTopics.java`, `MacroSeedSignatures.java`, `NodeTopicReconcileService.java`, `NodeContentCatalogService.java` (+ recursos do catálogo em `src/main/resources/content/nodes/**` ou classes Java), testes novos correspondentes.
- **Alterar:** `ContentReadiness.java`, `ContentTemplateProvider.java`, `CuratedContentSeedService.java`, `StudyContentSeedService.java`, `ComprehensiveContentSeedService.java`, `ContentEnrichmentService.java`, `ContentCoverageService.java`, `RoadmapCurationService.java`, `RoadmapSeedService.java`, `StudyPlanService.java` (somente filtragem de itens do pacote), `CuratedTopicAlias.java` (mantido p/ M3; depreciar depois), `ContentSeedController.java`/`ContentController.java` (relatórios/endpoint de reconciliação).
- **Testes a atualizar/adicionar:** `ContentCoverageServiceTest`, `ContentCoverageFillIntegrationTest`, `RoadmapSeedServiceTest`, `RoadmapSeedServiceIntegrationTest`, `CuratedContentSeedServiceTest`, `ContentTemplateProviderTest`, `StudyPlanServiceTest`, `EtapaLFlowIntegrationTest` e novos testes de catálogo/reconciliação/anti-repoluição.
- **Dados (Coder/humano):** backup do `data/studynotify.mv.db`, validação em cópia isolada, execução real de M3/M2 com relatório.
- **Frontend:** sem mudança obrigatória em M (UI já trata `contentStatus != READY` como "em preparação").
- **Documentação (Planner):** somente após M aprovada, atualizar `PROJECT.md`, `Projetos/StudyNotify.md` e `Dashboard.md`.

### Dependências, edge cases e riscos (Etapa M)
- **Dependências:** M1 → M3 → M2 (lotes) → M4; **N só inicia após M concluída com 40/40 `READY` reais**; M não depende de itens 3/4.
- **Edge cases:** `"Testes automatizados"` compartilha `Topic` com macro (M3 não esvazia esse `Topic`; gate exclui assinaturas macro; M2 adiciona `node-pack` no mesmo tópico); nó `"HTTP, DNS e redes"` (`backend`) já está `DONE` no banco real — **não rebaixar automaticamente** (revisão humana em `a definir` nas Próximas Ações); resumo manual do usuário não pode ser sobrescrito pelo catálogo; `roadmap-geral` (16 legados) permanece não-`READY`; repoluição por boots/endpoints admin precisa ser bloqueada; colisão unique na reconciliação; resumos auxiliares genéricos antigos ficam no banco (não deletar); tópicos macro e sua cobertura própria ficam fora do escopo.
- **Riscos:** queda esperada da cobertura de 100% falso para ~0% logo após M1 (comunicar antes); custo de autoria/revisão dos 40 pacotes (mitigado por lotes e testes de catálogo); `UnexpectedRollbackException` se capturar erro de constraint dentro de transação única (mitigado por pré-checagem); redução do progresso diário exibido em sessão em andamento após M3 (era progresso macro/falso); regressão de testes que codificavam o falso positivo; custo de boot do catálogo/reconciliação (medir em teste de integração; idempotência).

### Critérios de aceite (Etapa M)
1. Pós-M1, nenhum dos 40 nós fica `READY`: `coverageOf(node).contentStatus != READY`, `missing` não vazio; gate rejeita esqueleto de `RoadmapSeedService.buildSummaryContent` e resumo com corpo macro; `pack.summaryComplete` coerente com coverage; nenhum nó concluível.
2. Anti-repoluição: dois boots/`seedAll` consecutivos não criam itens macro nem resumos `GENERIC`/"Guia de estudo"/"Conteudo Abrangente" em tópicos de nó; `enrichSummary` em nó específico é no-op; `fillNodeCoverage` não planta macro/GENERIC.
3. M3 validada em cópia isolada do H2 real: itens macro plantados por alias nos tópicos de nó foram reapontados ao `Topic` macro de origem (ou `topic=null` em colisão); nenhuma linha de `Question`/`Flashcard`/`Exercise`/`QuestionAttempt`/`ExerciseCompletion` apagada; SRS preservado; 2ª execução = 0 mudanças; tópico macro `"Testes automatizados"` não é esvaziado.
4. M2: 40/40 nós das 5 trilhas com pacote específico (8 seções canônicas acima do piso de substância, >= 8 questões com 4 opções plausíveis/distintas + explicação, >= 5 flashcards, >= 2 exercícios, `docsUrl` oficial, tag `node-pack`); teste de catálogo valida os 40; seed idempotente (2ª execução sem duplicatas, sem sobrescrever resumo manual); `coverageOf(node).isReady()` para 40/40; `roadmap-geral` (16) segue não-`READY`.
5. Nenhum dado/histórico do usuário apagado; nó `DONE` histórico não é auto-rebaixado.
6. `mvn test` verde (baseline 193 + novos testes) e `npm run build` verde em `frontend/`.
- **Validação:** JUnit por subetapa + suíte completa + build frontend + cópia isolada do H2 com backup prévio + conferência por API (coverage/today/restarts).
- **Git (Coder, conforme `GIT_PROTOCOL.md`):** `fix/node-content-gate` (M1) → `chore/node-content-reconcile` (M3) → `feature/node-content-catalog-<trilha>` (M2, 5 lotes) → M4 (testes/fechamento). Cada branch parte de `master` atualizada após integração da anterior; Planner não executa Git.

## Etapa N — Fechar atalhos de conclusão / K4 real (item 2 da auditoria; planejada em 2026-12-29)

> **Prioridade:** segunda etapa; **só inicia após M integrada e validada (40/40 `READY` reais)** — caso contrário, com o gate real de conteúdo e sem atalhos, a trilha ficaria sem nenhum nó concluível.
> **Objetivo:** nenhum nó, tarefa ou plano pode ser marcado como concluído sem atividade real do dia no nó; remover `+1`, `max(source, progressCount)`, `DONE` manual e bypass `nodeAlreadyDone`; avanço e `TRAIL_COMPLETE` coerentes com nós prontos/restantes.

### Escopo incluído / excluído
- **Incluído:** `StudyPlanService` (progresso, metas, acerto, `COMPLETE_NODE`, avanço, `dayStatus`/`trailComplete`, `ensureTasks`), `RoadmapService` (`updateNodeStatus`, `nextRecommended`/prontidão), consultas filtradas por itens reais específicos do nó, `StudyPlanController`/`RoadmapController` (400 em ajuste manual/DONE manual), UI (`StudyTaskList.tsx`, `StudyPage.tsx`, `RoadmapView.tsx`, `RoadmapPath.tsx`, `api.ts`), testes.
- **Excluído:** notificações/e-mail (item 3), deploy/Docker/Flyway/segurança (item 4), README/.env/higiene (Etapa O), catálogo de conteúdo (M), rebaixar automaticamente nó `DONE` histórico, apagar histórico/tentativas.

### 1) Fechar `+1` / progresso manual e `max(source, progressCount)`
- **Hoje (verificado):** `StudyTaskList.tsx:304–308` exibe `+1` para tarefas não `DONE` e != `COMPLETE_NODE`; `StudyPage.tsx:918–928` (`adjustTask`) engole erro no `catch`; `StudyPlanController.taskProgress:85–91` usa `delta == null ? 1 : delta`; `StudyPlanService.adjustTaskProgress:304–323` soma `delta` em `progressCount` e salva; `refreshPlan:437` usa `max(source, task.getProgressCount())` → valor inflado permanece mesmo após `undo` de exercício ou fonte real menor.
- **Backend (alvo):** `adjustTaskProgress` rejeita qualquer tentativa de ajuste manual (`delta > 0`, inclusive body vazio que vira `delta=1`) em tarefas com fonte real — **lançar `IllegalArgumentException` antes do `try` interno (linhas 313–321), pois aquele `catch (Exception)` engole a exceção e devolveria 200**; `ApiExceptionHandler:40–44` converte em HTTP 400. Mensagem clara (ex.: "O progresso desta tarefa vem das atividades reais; conclua a atividade correspondente."). `refreshPlan:437`: `progress = clamp(sourceProgress, 0, target)` — **nunca** `max` com `progressCount` persistido; `progressCount` salvo é sempre derivado da fonte (ou 0). (Para `delta <= 0`, proposta: rejeitar igualmente — ajuste manual não faz sentido em tarefa com fonte real.)
- **Frontend (alvo):** remover botão `+1` de `StudyTaskList.tsx:304–308`; em `StudyPage.tsx` exibir o erro retornado pelo backend (`setPlanError(err.message)`) e recarregar o plano, em vez de ignorar.
- **Testes:** `StudyPlanServiceTest.adjustTaskProgress_clampsWithinTarget` (326–339) reescrito para esperar `IllegalArgumentException`; `StudyPlanControllerTest` (58–59) esperando 400 quando o service lança; novo teste de `undo` de exercício refletindo imediatamente no progresso; teste de `progressCount` inflado antigo sendo zerado/substituído pelo valor real no `refresh`.

### 2) Fontes reais e metas por tarefa (K4 real; `topicId` do nó obrigatório — nunca contagem global)
> Regra transversal (**proposta técnica recomendada**): todas as contagens de nó devem filtrar **itens reais específicos do nó** (predicado de M) e nunca cair em contagem global quando `topicId == null` (`countSince(dayStart)`, `countReviewedSince(dayStart, null)`). Para o tópico compartilhado `"Testes automatizados"` (macro + nó), consultas precisam excluir questões/flashcards/exercícios macro (`MacroSeedSignatures`) — sugerido adicionar queries em `QuestionAttemptRepository`/`ExerciseCompletionRepository`/`FlashcardRepository` filtrando pelos IDs dos itens reais do nó (pacote pequeno: ~8–10 itens).
- **`READ_CONTENT`:** manter regra atual (`ReadingProgress.status == DONE` do `summaryId`, `sourceProgress:582–591`), aceitando leitura concluída anterior no dia/registro.
- **`ANSWER_QUESTIONS`:** contar `QuestionAttempt` do dia (`createdAt >= dayStart`) **apenas de questões reais específicas do nó**; exigir `target > 0` (nunca `target <= 0` conclui); `quizAccuracyMet` (614–629) sobre essas tentativas com `minQuizScore` (default 70%, `target > 0` obrigatório). **Proposta técnica:** contar questões **distintas** respondidas no dia para a meta e para o acerto (hoje `countSinceAndTopic`/`countCorrectSinceAndTopic` contam tentativas repetidas da mesma questão — 1 questão repetida 10x pode inflar meta e 100%).
- **`DO_EXERCISE`:** contar `ExerciseCompletion` do dia (`countCompletedByTopicSince` já filtra `completedAt >= :since` e `ex.topic.id`; `complete()` faz upsert por `exerciseId`, sem dupla contagem do mesmo exercício) **somente de exercícios reais específicos do nó**; `target >= 1` (`ensureTasks:374–379` usa `min(goal.dailyExercises, dailyExerciseCap, exerciciosReaisDoNo.size())`); nunca usar `progressCount` persistido; `undo` reflete no refresh.
- **`REVIEW_FLASHCARDS`:** hoje `targetCount = min(3, due)` é congelado na criação (`ensureTasks:381–388`) e não é recalculado por `upgradeExistingTasks`; `refreshPlan:442–444` marca `DONE` quando `targetCount <= 0 && contentReady`; `StudyPage.tsx:873` abre fallback `/api/flashcards` (cartas **não devidas**) quando 0 devidos. **Alvo:** recalcular `target` dinamicamente no `refreshPlan` com base em flashcards reais específicos do nó: `dueNow = findDueByTopic(today, topicId)` filtrado, `reviewedToday = countReviewedSince(dayStart, topicId)` filtrado (nunca `topicId == null`), `effectiveTarget = min(3, dueNow + reviewedToday)` com pack real (`realFlashcards >= 1`); `DONE` quando `reviewedToday >= effectiveTarget`; `0 devidos` legítimo (`dueNow == 0 && contentReady && pack real`) pode concluir sem revisão **somente** se calculado dinamicamente (nunca `targetCount` congelado). UI: informar "0 flashcards devidos hoje" e não induzir revisão de cartas não devidas como se fossem devidas; se mantiver revisão extra, rotular explicitamente como revisão antecipada do tópico (detalhe de rótulo `a definir`).
- **`COMPLETE_NODE`:** derivado exclusivamente dos demais critérios reais (`othersDone && hasContentTasks && quizMet && contentReady && node != null`).

### 3) Fechar `DONE` manual e bypass `nodeAlreadyDone`
- **Backend — `RoadmapService.updateNodeStatus` (114–131):** hoje permite `DONE` manual exigindo só `coverage.isReady()` (zero atividades). **Proposta default:** bloquear transição manual para `DONE` via `PUT /api/roadmaps/nodes/{id}/status` lançando `IllegalArgumentException` (HTTP 400 em `RoadmapController:119–122`) com orientação "Conclua o nó pelas atividades do plano do dia"; manter permitidas as demais transições (`TODO`, `IN_PROGRESS`) e reabertura (`DONE` → `TODO`, que já limpa `completedAt` na linha 129); `DONE` em nó já `DONE` pode ser idempotente. *(Alternativa `a definir` com o usuário: validar todos os critérios K4 dentro da própria API em vez de bloquear.)*
- **`RoadmapView.tsx:416–419`:** remover botão "Concluir" (`DONE`); manter "Em andamento" (`IN_PROGRESS`), "Estudar no plano do dia"/"Abrir no plano do dia" (`onStudyNode`, preservando abertura de nó `PREPARING` para inspeção conforme `selectNodeInternal:276–284` e `RoadmapPath.tsx:81,117–119` "Abrir") e "Reabrir" (`420–423`).
- **`StudyPlanService.refreshPlan:464–465`:** remover `|| RoadmapService.STATUS_DONE.equals(node.getStatus())` — hoje ele marca `COMPLETE_NODE` `DONE` (e reafirma o nó) mesmo sem `othersDone && hasContentTasks && quizMet`.
- **`StudyPlanService.updatePlanStatus:648–649`:** remover `nodeAlreadyDone ||` de `gateSatisfied`; revisar o ramo `if (nodeAlreadyDone && dailyGoalMet(...)) plan.setStatus("DONE")` (658–660) para não declarar plano `DONE` sem atividades/gates (proposta: `plan.status = DONE` apenas com `allDone && gateSatisfied`, ou via `finishDay` → `FINISHED`, que `updatePlanStatus:632–636` já preserva).
- **Reabertura no mesmo dia (edge case):** ao reabrir nó concluído hoje, `refreshPlan` recalcula com base nas atividades já registradas no dia e pode re-concluir na hora sem nova evidência. **Proposta default (a definir como detalhe técnico):** nova coluna nullable `reopenedAt` em `RoadmapNode` (compatível com `ddl-auto=update`), gravada quando `updateNodeStatus` tira o nó de `DONE`; as fontes temporais (`QuestionAttempt.createdAt`, `ExerciseCompletion.completedAt`, `Flashcard.lastReviewedAt`, conclusão de leitura) passam a exigir evidência posterior a `reopenedAt` para re-concluir. Validar no schema/H2 cópia antes.

### 4) Avanço e estados sem falso `TRAIL_COMPLETE`
- **`nextReadyNodeId` (529–542):** hoje cai em `roadmapService.nextRecommended(slug)` (69–79) quando `path.nextNodeId()` é `null`; `nextRecommended` **ignora prontidão de conteúdo** e pode devolver nó `PREPARING`/bloqueado. **Alvo:** remover fallback para nó não-`READY`; retornar somente nó `TOPIC` não `DONE`, pré-requisito `DONE`/nulo, `coverage.isReady()` e preferencialmente ≠ nó atual (alinhado a `RoadmapService.path:154–156`, que já faz `!done && !blocked && cov.isReady()`).
- **`RoadmapService.nextRecommended` (69–79) / `GET /api/roadmaps/{slug}/next` (`RoadmapController:50–55`):** propor filtrar por `coverage.isReady()` (ou delegar a `path(slug, null).nextNodeId()`) para não exibir "proximo recomendado" (`RoadmapView.tsx:342`) em nó em preparação; **atenção:** `RoadmapServiceTest`/mocks sem `coverageService` precisam ser atualizados.
- **`advanceNodeIfDone` (499–526):** quando `nextId == null`, não marcar `plan.status = DONE` como fim de trilha se ainda há nós não `DONE` (só `DONE` por `dailyGoalMet` — ramo 501–507 — ou quando `isTrailComplete` real).
- **`dayStatus` (817–825) e `isTrailComplete` (827–830):** hoje `nodeDone && !hasNext → "TRAIL_COMPLETE"` e `trailComplete=true` mesmo com nós `PREPARING`/`BLOCKED`/`TODO` restantes. **Alvo:** `TRAIL_COMPLETE`/`trailComplete=true` **somente** quando **todos** os nós `TOPIC` da trilha estão `DONE`; quando o nó atual está `DONE` e restam nós não concluídos porém nenhum pronto (`nextReadyNodeId == null`), retornar novo `dayStatus` próprio (proposta: `"NO_READY_NODE"` ou `"PREPARING_NEXT"` — **nome a definir**) com `trailComplete=false` e mensagem clara ("Nós restantes em preparação de conteúdo" / similar), sem badge "Trilha concluída" (`StudyTaskList.tsx:252–254`); manter "Encerrar o dia" visível nesse estado (`239`) e não mostrar "Continuar para o proximo no" (`244–248`, pois não há próximo pronto). Revisar também o rótulo `GOAL_MET` quando há próximo pronto (preservar contrato usado pela UI ou alinhar UI no mesmo PR).
- **UI:** `StudyTaskList.tsx` (tipos/estados, fluxo do `+1`, chip de flashcards `sem meta` quando `DONE` com 0 devidos — mostrar "0 devidos"/"concluido"), `StudyPage.tsx` (`adjustTask` com erro visível), `api.ts` (tipo/union de `dayStatus`), `RoadmapPath.tsx` (abertura de `PREPARING` como inspeção, sem sugerir que avança).

### Arquivos e responsabilidades (Etapa N — execução por **Coder**)
- **Backend:** `StudyPlanService.java` (`adjustTaskProgress`, `refreshPlan`, `updatePlanStatus`, `advanceNodeIfDone`, `nextReadyNodeId`, `dayStatus`, `isTrailComplete`, `sourceProgress`, `quizAccuracyMet`, `buildCriteria`, `ensureTasks`, `pick*`), `RoadmapService.java` (`updateNodeStatus`, `nextRecommended`), `RoadmapNode.java` (`reopenedAt` nullable — proposta), `QuestionAttemptRepository.java`/`ExerciseCompletionRepository.java`/`FlashcardRepository.java`/`ReadingProgressRepository.java` (consultas filtradas por itens reais específicos/distintas), `StudyPlanController.java`/`RoadmapController.java` (400 em ajuste manual/`DONE` manual; sem catch que engula), `ApiExceptionHandler.java` (confirmar mensagem).
- **Frontend:** `components/StudyTaskList.tsx`, `components/RoadmapPath.tsx`, `RoadmapView.tsx`, `StudyPage.tsx`, `api.ts`, `styles.css` (se novos badges/estados).
- **Testes:** `StudyPlanServiceTest`, `StudyPlanControllerTest`, `RoadmapServiceTest`, `RoadmapControllerTest`, `EtapaLFlowIntegrationTest` (atualizar `makeReady` 139–158 e fluxos 59–65 ao gate real, sem atalho `DONE`), novos testes (rejeição de `+1`/400; sem `max(source, progressCount)`; `undo`; questões distintas; flashcards 0 devidos/dinâmico; `DONE` manual bloqueado; `nodeAlreadyDone` não auto-conclui; `nextReadyNodeId` só `READY`; novo `dayStatus` sem `TRAIL_COMPLETE`; `TRAIL_COMPLETE` só com todos `DONE`; reabertura sem re-conclusão imediata se `reopenedAt`).
- **Documentação (Planner):** só após N aprovada.

### Dependências, edge cases e riscos (Etapa N)
- **Dependências:** M concluída e integrada (40/40 `READY`). N não depende dos itens 3/4.
- **Edge cases:** tópico compartilhado `"Testes automatizados"` (macro + nó — contagens precisam filtrar itens reais do nó); tentativas repetidas da mesma questão no dia; questão/flashcard/exercício de outro tópico ou macro não conta; exercício concluído ontem e re-concluído hoje atualiza `completedAt` (conta 1) e `undo` apaga o registro; flashcards com 0 devidos vs revisão antecipada vs revisão de outro tópico; plano legado com `topicId == null` nunca usa contagem global como prova do nó; plano de dia anterior `DONE`/`FINISHED` não é reaberto; `selectNode` de nó `PREPARING` continua permitido para inspeção mas não conclui nem avança; reabertura no mesmo dia; nó `DONE` histórico (`"HTTP, DNS e redes"`) sem rebaixamento automático.
- **Riscos:** regressão do fluxo L2/L3 (avanço mesmo dia, `selectNode`, `finishDay`); testes antigos assumem `DONE` manual/`makeReady` genérico; mudança de contrato de `dayStatus` exige alinhar backend/frontend no mesmo PR; planos antigos com `progressCount` inflado "caem" para o progresso real (esperado e correto, sem apagar tarefas); `reopenedAt` altera schema (nullable, testar em cópia do H2); performance das queries filtradas por IDs (pacote pequeno por nó).

### Critérios de aceite (Etapa N)
1. Nenhum caminho HTTP/UI marca nó `DONE` sem atividades reais: `PUT /nodes/{id}/status` com `DONE` → 400 com orientação (salvo nó já `DONE` idempotente); botão "Concluir" removido de `RoadmapView`; `COMPLETE_NODE` só com `othersDone && hasContentTasks && quizMet && contentReady`.
2. `+1` removido; `POST /tasks/{id}/progress` com `delta > 0` (ou body vazio → default 1) → 400 com motivo; `progressCount` sempre derivado da fonte real (sem `max` com valor antigo); `undo` de exercício reflete imediatamente.
3. Metas/acerto contam somente atividades reais do dia no `topicId` do nó e em itens reais específicos (não globais, não macro, não `generico`; proposto contar questões distintas); `target <= 0` nunca conclui questões/exercícios.
4. `REVIEW_FLASHCARDS` recalcula devidos dinamicamente e só conclui com 0 realmente devidos (com `contentReady` e pack real) ou revisões reais do dia >= meta; UI não induz cartas não devidas como devidas.
5. `nodeAlreadyDone` não auto-conclui `COMPLETE_NODE`/plano; `nextReadyNodeId` nunca devolve nó não-`READY`/bloqueado/`DONE`; `/next` não sugere nó `PREPARING` como próximo a estudar.
6. `TRAIL_COMPLETE`/`trailComplete=true` somente com todos os nós `TOPIC` da trilha `DONE`; com nó atual concluído e restantes em preparação/bloqueados, novo `dayStatus` (`nome a definir`) com `trailComplete=false`, mensagem clara, sem badge "Trilha concluída" e com "Encerrar o dia" disponível.
7. Reabertura no mesmo dia não re-conclui imediatamente sem nova evidência (se `reopenedAt` aprovado/implementado; caso contrário, registrar decisão `a definir`).
8. `mvn test` verde (baseline atualizada) e `npm run build` verde; fluxo manual no `backend` (nó do catálogo M): concluir leitura + questões (>= meta e >= 70%) + exercício + flashcards ⇒ nó `DONE` e avanço para o próximo pronto; sem atividades, nenhum nó conclui.
- **Validação:** testes unitários/integração + `mvn test` + `npm run build` + teste manual em cópia/ambiente local com backup do H2 (validar também plano real existente, ex.: plano id 185 `backend`, nó `"Git e fluxo de trabalho"`, abrindo sem erro e refletindo progresso real).
- **Git (Coder, conforme `GIT_PROTOCOL.md`):** branch sugerida `fix/plan-activity-completion-gate` a partir de `master` com M integrada (pode dividir em `fix/plan-progress-source` → `fix/plan-completion-gate` → `fix/day-status-trail-complete` se o humano preferir). Planner não executa Git.

## Etapa O — Limpeza documental e higiene (item 5 da auditoria; planejada em 2026-12-29)

> **Prioridade:** terceira e última; **só inicia após N integrada** (o README deve refletir o comportamento real pós-M/N). Execução por **Coder**; o Planner apenas registra o plano e atualiza a nota após validação.
> **Objetivo:** eliminar documentação falsa/desatualizada e arquivos temporários versionados, sem alterar comportamento funcional.

### Escopo incluído / excluído
- **Incluído:** corrigir `README.md`; limpar `.env.example`; remover `temp_notice.md` e `tmp.txt` do Git; confirmar build/testes e working tree limpo.
- **Excluído:** qualquer mudança funcional de código (pertence a M/N ou itens 3/4); correções de notificação/e-mail (item 3); Docker/Flyway/segurança (item 4); reescrever histórico Git; documentar deploy como validado (não há hospedagem validada — permanece `a definir`).

### 1) `README.md` (alinhar ao comportamento real verificado em 2026-12-29)
- **Notificação:** corrigir a seção "Como funciona a notificação", que hoje afirma geração a cada `interval-ms` (linha ~108). O real: `NotificationService.scheduledCheck()` usa `@Scheduled(cron = "0 * * * * *")` (verifica a cada minuto) e dispara quando `studynotify.notification.time` ou o horário de um item da checklist com `notificationEnabled=true` coincide com o minuto atual; `studynotify.notification.interval-ms` (`NOTIFICATION_INTERVAL_MS`) **não é lido** para intervalo de envio (`tick()` não tem chamador em `src/main`, só em teste).
- Remover a afirmação de "notificação inicial com delay 0" (linha ~160 — não corresponde ao código).
- Remover os defaults fictícios `seu-email@gmail.com` / `sua-senha-de-app` (linhas 36, 44–45): `application.properties:3–4` usa `${MAIL_USERNAME:}` / `${MAIL_PASSWORD:}` (vazios por padrão).
- Corrigir "não pode ser fechada manualmente" (linha ~111): existe `POST /api/notifications/dismiss`.
- Documentar `STUDYNOTIFY_NOTIFICATION_TIME` (relaxed binding de `studynotify.notification.time`; não há mapeamento explícito de `NOTIFICATION_TIME` em `application.properties`) e o horário por item de checklist.
- Atualizar o status real das 5 trilhas/conteúdo após M/N (nós sem pacote seguem "em preparação"; não prometer cobertura total sem curadoria do catálogo) e apontar itens 3/4 como `a definir`/fora da sequência. Não inventar arquitetura/deploy.

### 2) `.env.example` (UTF-8 limpo, sem segredos, alinhado ao código real)
- Reescrever as strings corrompidas com `U+FFFD` em UTF-8 limpo (linhas com `variável`, `Notificações`, `Você`, `desativá-la`).
- Corrigir `DeixeMAIL_USERNAME` → `Deixe MAIL_USERNAME` (espaço faltando).
- `NOTIFICATION_INTERVAL_MS`: remover ou comentar explicitamente que não é lido pelo `NotificationService` atual (não induzir a erro); documentar `STUDYNOTIFY_NOTIFICATION_TIME` (horário do cron) e que o horário de checklist é por item.
- Não adicionar segredos; não tocar/versionar o `.env` real do usuário (que tem `EMAIL_ENABLED=true` e SMTP preenchido).

### 3) Remoção de arquivos temporários versionados
- `git rm temp_notice.md tmp.txt` (sem referência no código; `temp_notice.md` tem `?` literais/status `"Conclu?do"`; `tmp.txt` tem caracteres de controle/`\f` e checklist antiga). Conferir com busca em `src/`, `frontend/`, `pom.xml`, scripts e `.gitignore` antes de remover.

### Arquivos e responsabilidades (Etapa O — execução por **Coder**)
- Alterar: `README.md`, `.env.example`. Remover (Git): `temp_notice.md`, `tmp.txt`. Documentação: `PROJECT.md`, `Projetos/StudyNotify.md`, `Dashboard.md` (Planner, após validação).
- **Edge cases:** não documentar comportamento ainda não implementado (conferir M/N antes); manter compatibilidade das chaves que o `application.properties`/`EnvLoader` leem; validar encoding sem BOM e sem `U+FFFD`; remover arquivo só após confirmar ausência de referências.
- **Riscos:** remover variável que algum script humano usa (explicar no README/comentário); README divergir se M/N mudarem depois (por isso O é último); commit de exclusão de arquivos (Coder segue `GIT_PROTOCOL.md`).
- **Critérios de aceite:** `README.md` sem as afirmações falsas listadas (cron/horário de notificação, `dismiss`, credenciais vazias, sem "delay 0"/"interval-ms" como gatilho); `.env.example` sem `U+FFFD`, com `Deixe MAIL_USERNAME` corrigido, `NOTIFICATION_INTERVAL_MS` explicado/removido e `STUDYNOTIFY_NOTIFICATION_TIME` documentado; `temp_notice.md`/`tmp.txt` ausentes do working tree e do índice Git; `git status` limpo; `mvn test` e `npm run build` verdes; nenhum segredo real no diff.
- **Validação:** revisão do diff + busca por `U+FFFD` + `git status` + `mvn test` + `npm run build`.
- **Git (Coder, conforme `GIT_PROTOCOL.md`):** branch `chore/docs-and-repo-hygiene` a partir de `master` com N integrada. Planner não executa Git.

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
- **Já implementado na Etapa L (histórico; não é mais proposta aberta):** `contentStatus` como enum `READY`/`GENERIC`/`EMPTY` (`ContentReadiness`), coluna `nodeId` em `StudyPlanTask`, endpoint `POST /api/study-plan/finish-day`, caminho visual via `GET /api/roadmaps/{slug}/path` (`RoadmapService.path`, consumido por `RoadmapPath.tsx`), avanço no mesmo dia com porteiro suave ("Continuar"/"Encerrar o dia").
- **Abertas para as Etapas M/N (propostas técnicas — confirmar/ajustar na implementação):**
  - Mecanismo/nome exato de proveniência do catálogo (`node-pack` e nomes de utilitários `MacroTopics`/`MacroSeedSignatures`/serviços de catálogo e reconciliação).
  - Limiares mínimos de substância por seção CCS (piso de ~200 chars/seção e ~2500 total são proposta a calibrar nos testes) e formato físico do catálogo (classes Java vs. YAML/JSON em `src/main/resources/content/nodes/`).
  - Disparo da reconciliação M3: `ApplicationRunner` idempotente no boot vs. endpoint manual `POST /api/content/reconcile-node-topics` (ou ambos); política de colisão de unique no reapontamento (`topic=null` como fallback proposto).
  - Contagem de questões do dia: tentativas vs. questões distintas (proposta: distintas para meta e acerto) e consulta filtrada por IDs de itens reais específicos do nó (inclui o tópico compartilhado `"Testes automatizados"`).
  - Tratamento pós-reabertura de nó `DONE` no mesmo dia (`reopenedAt` em `RoadmapNode` + filtro temporal é proposta default; detalhe técnico `a definir`).
  - Nome do novo `dayStatus` para "nó atual concluído, restantes em preparação/bloqueados" (propostas: `NO_READY_NODE`/`PREPARING_NEXT`) e regra exata do status do plano nesse caso.
  - Rótulo/estratégia de UI para revisão antecipada de flashcards quando 0 devidos (não induzir como "devidos").
  - Exibição de `roadmap-geral` (16 nós legados) no seletor padrão vs. apenas rotulado como legado/em preparação — destino definitivo segue `a definir` (fora da sequência atual).
  - Política de curadoria dos 16 nós legados de `roadmap-geral`: mantidos como legado "em preparação" agora (decisão de escopo de M confirmada), sem ordem futura de curadoria (`a definir`).
  - Destino dos resumos auxiliares genéricos antigos (`"Guia de estudo - ..."`, `"Conteudo Abrangente - ..."`) que ficam no banco sem apagar em M — eventual limpeza futura `a definir`.