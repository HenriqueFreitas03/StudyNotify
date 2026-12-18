# StudyNotify - Etapa K: Conteúdo profundo + Atividade do Dia integrada ao Roadmap

## Status
- **Estado**: EM DESENVOLVIMENTO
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
- [ ] K1 - Cobertura de conteúdo por nó: ampliar `ContentCoverageService` para medir pack completo por nó; relatório por roadmap (já retorna minQuestions, minFlashcards, minExercises por roadmap).
- [x] K2 - Curadoria/seed de conteúdo profundo: completar nós prioritários (fundamentos/backend) com resumo CCS profundo + questões + flashcards + exercícios + docsUrl (cobertura 100% em todas as trilhas).
- [x] K3 - Plano do dia por roadmap: UI seleciona roadmap; `StudyPlanService` gera tarefas do pacote do nó; múltiplos exercícios/questões rastreáveis (validação manual "Hoje → nó → concluir → próximo" ok).
- [x] K4 - Conclusão por atividades: completar nó pelas atividades do dia (não só leitura); exibir progresso claro (x/y, % acerto) - gate quizMet + hasContentStatus ok.
- [ ] K5 - Busca avulsa unificada: filtros por tipo/tópico/roadmap; abrir/praticar conteúdo fora do plano (SearchController parcialmente atualizado).
- [ ] K6 - QA/validação: testes service/controller, `mvn test`, `npm run build` em `frontend/`; validação manual do fluxo "Hoje → nó → concluir → próximo" (166 testes passam, build ok).

## Critérios de Aceite
- [ ] Selecionar um roadmap em "Hoje" gera/mostra plano do dia daquele roadmap.
- [ ] O plano do dia mostra pacote do nó atual: resumo, questões, flashcards e exercícios com progresso.
- [ ] Concluir as atividades requeridas marca o nó como DONE e avança o próximo recomendado.
- [ ] Cada nó TOPIC dos roadmaps prioritários atinge metas mínimas de conteúdo (summary CCS + questões + flashcards + exercícios + docsUrl).
- [ ] Busca global encontra conteúdo avulso por tipo (incluindo questões/exercícios/flashcards) e permite abrir/praticar.
- [ ] `mvn test` e `npm run build` passam; sem regressão no fluxo atual.

## Decisões Registradas
- 70% de acerto mínimo no quiz para concluir o nó (configurável via `studynotify.study-plan.min-quiz-score:70`).
- Prática avulsa conta para progresso do dia quando o tópico coincide com o nó do plano (default adotado).
- Defaults de cobertura por nó: 8 questões / 5 flashcards / 2 exercícios.
- Próximos passos: validar fluxo manual, ajustar `StudyPlanService` para marcar nó DONE quando todos os critérios atendidos, persistir decisões em `PROJECT.md` e nota Obsidian.

## Próximas Ações
- [ ] Finalizar K3/K4: ajustar `refreshPlan` / `updatePlanStatus` para marcar nó DONE quando todos os critérios atendidos (quizMet + hasContentTasks).
- [ ] Ajustar `RoadmapView.tsx` para mostrar pacote do nó (limites vindos do relatório de cobertura, docsUrl, CTA estudar no plano do dia).
- [ ] Validar `mvn test` e `npm run build` em `frontend/`.
- [ ] Atualizar nota Obsidian `Projetos/StudyNotify.md` com status/decisões/observações.