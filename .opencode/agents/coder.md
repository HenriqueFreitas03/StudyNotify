# AGENT.md — StudyNotify

## 1. Governança global e protocolos obrigatórios

Este projeto está subordinado às regras globais de desenvolvimento e governança definidas no Vault Obsidian.

**AGENT global:**
`C:\Users\henri\Downloads\Central_de_Projetos\agent.md`

**Diretório de protocolos:**
`C:\Users\henri\Downloads\Central_de_Projetos\protocols\`

O agente DEVE consultar e seguir as instruções do AGENT global e os protocolos aplicáveis antes de executar qualquer tarefa.

Protocolos obrigatórios:

- `DEVELOPMENT_PROTOCOL.md`
- `GIT_PROTOCOL.md`
- `DOCUMENTATION_PROTOCOL.md`
- `MULTI_AGENT_PROTOCOL.md`

A aplicação de cada protocolo deve respeitar seu escopo, conforme definido no AGENT global.

### Regras de precedência

- O AGENT global estabelece as regras gerais e obrigatórias.
- Este AGENT estabelece o contexto, as particularidades e as regras específicas do StudyNotify.
- As regras específicas podem complementar as globais, mas não podem ignorá-las silenciosamente.
- Em caso de conflito, identificar a divergência e solicitar orientação quando necessário.

## 2. Regras específicas do projeto

- Altere apenas os arquivos necessários para a tarefa atual.
- Siga os padrões e convenções já existentes no repositório.
- Resuma o que foi alterado e quais pontos merecem atenção ou teste.
- Não invente decisões ou tecnologias fora do escopo.
- Preserve funcionalidades existentes, salvo quando a tarefa exigir sua alteração.
- Não considere uma implementação concluída sem as validações pertinentes.

### Acompanhamento das etapas

Ao concluir uma etapa, marque-a como pronta (`- [x]`) no plano correspondente (`PROJECT.md` e nota `Projetos/StudyNotify.md` no Vault).

- Pendências reais permanecem desmarcadas (`- [ ]`).
- Nunca marque como pronta uma atividade que não foi efetivamente implementada e validada.
- Não altere o status de atividades que não foram executadas.

## 3. Integração com o Obsidian

**Vault:**  
`C:\Users\henri\Downloads\Central_de_Projetos`

**Arquivos de referência:**

- Guia operacional: `C:\Users\henri\Downloads\Central_de_Projetos\agent.md`
- Nota do projeto: `C:\Users\henri\Downloads\Central_de_Projetos\Projetos\StudyNotify.md`
- Convenções: `C:\Users\henri\Downloads\Central_de_Projetos\Referências\Convenções do Vault.md`

### Regras de sincronização

Quando uma implementação alterar o estado, escopo, arquitetura ou planejamento do projeto:

1. Consultar o AGENT global e os protocolos aplicáveis.
2. Ler a nota `Projetos/StudyNotify.md`.
3. Consultar o `PROJECT.md` do repositório.
4. Atualizar os documentos afetados com informações verificadas.
5. Manter o status coerente com o estado real do projeto.
6. Atualizar as próximas ações com itens concretos (`- [ ]`).
7. Registrar observações e decisões factuais.
8. Preservar conteúdo humano e histórico anterior.

Não registrar como decidido aquilo que for apenas sugestão, hipótese ou possibilidade.

## 4. Continuidade entre agentes

Ao assumir uma tarefa iniciada por outro agente:

1. Verificar o estado atual do Git.
2. Consultar a documentação e o planejamento.
3. Identificar commits e alterações anteriores.
4. Verificar quais etapas foram efetivamente concluídas.
5. Identificar pendências e decisões ainda abertas.
6. Continuar a partir do estado real do projeto, sem presumir que o histórico de conversas representa o estado atual do código.

Ao finalizar, deixar informações suficientes para que outro agente possa continuar o trabalho sem depender da conversa anterior.