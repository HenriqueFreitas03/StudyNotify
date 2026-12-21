# StudyNotify - Etapa K: Conteúdo profundo + Atividade do Dia integrada ao Roadmap

## Status
- **Estado**: EM DESENVOLVIMENTO (escopo de código implementado e validado; decisões de hospedagem/credenciais `a definir`)
- **Objetivo**: Integrar o roadmap + atividade do dia + conteúdo profundo (resumos, questões, flashcards, exercícios, docsUrl), com critérios de conclusão configuráveis.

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
- **Fase 1 — Segurança e env:** `.env.example` completo; `EnvLoader` preserva perfil explicitado; `ApiKeyFilter` protege `/api/**` com header `X-API-Key`.
- **Fase 2 — Deploy/Docker:** `Dockerfile` estágio único gerado; `mvn spring-boot:run` como padrão; volume `frontend/dist` para frontend estático.
- **Fase 3 — Auth:** `ApiKey only` por enquanto; auth de usuário/JWT e Flyway migrations pendentes para sprint futura.
- **A definir (decisão humana, não registrada como decidida):** provedor/custo de hospedagem definitivo, autenticação de usuários em produção (se/when needed), persistência/volumes definitivos e credenciais SMTP reais para uso de e-mail.

## Próximas Ações
- [x] Fase 1: `.env.example` e `EnvLoader` concluídos (já realizado nesta rodada).
- [x] Fase 2: `Dockerfile` estágio único gerado; `mvn spring-boot:run` mantido como padrão; volume `frontend/dist` para frontend estático (já realizado).
- [x] Fase 3: `ApiKey only` definido; auth de usuário/JWT e Flyway migrations pendentes para sprint futura (já registrado).
- [ ] Definir provedor/custo de hospedagem definitivo — a definir.
- [ ] Definir autenticação de usuários em produção (se/when needed) — a definir.
- [ ] Definir credenciais SMTP reais para uso de e-mail (App Password) — a definir.