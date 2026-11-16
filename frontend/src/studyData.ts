export interface StudyQuestion {
  id: number;
  topic: string;
  question: string;
  options: string[];
  answer: number;
  explanation: string;
}

export interface StudySummary {
  id: number;
  topic: string;
  title: string;
  content: string;
}

export const QUESTIONS: StudyQuestion[] = [
  {
    id: 1,
    topic: 'Java',
    question: 'Qual recurso do Java 17+ permite criar classes imutáveis de dados com menos boilerplate?',
    options: ['Records', 'Sealed classes', 'Text blocks', 'Pattern matching'],
    answer: 0,
    explanation: 'Records geram automaticamente construtor, accessors, equals, hashCode e toString para dados imutáveis.',
  },
  {
    id: 2,
    topic: 'Spring Boot',
    question: 'Em @Transactional, qual propagação cria uma nova transação independente da atual?',
    options: ['REQUIRED', 'REQUIRES_NEW', 'SUPPORTS', 'NOT_SUPPORTED'],
    answer: 1,
    explanation: 'REQUIRES_NEW sempre inicia uma nova transação, suspendendo a atual.',
  },
  {
    id: 3,
    topic: 'Estrutura de Dados',
    question: 'Em um HashMap, colisões de hash são resolvidas tipicamente por:',
    options: ['Busca linear no array', 'Encadeamento (listas/árvores) nos buckets', 'Rehash imediato de todos os itens', 'Descarte do novo elemento'],
    answer: 1,
    explanation: 'Buckets armazenam listas (ou árvores em Java 8+) para tratar colisões.',
  },
  {
    id: 4,
    topic: 'Arquitetura',
    question: 'No padrão cache-aside, a aplicação:',
    options: ['Lê sempre do cache e ignora o DB', 'Consulta o cache; em miss, lê do DB e popula o cache', 'Escreve no DB e no cache simultaneamente', 'Usa apenas write-through'],
    answer: 1,
    explanation: 'Cache-aside: app verifica cache; miss -> DB -> atualiza cache.',
  },
  {
    id: 5,
    topic: 'React',
    question: 'Para evitar vazamento de memória em useEffect com subscrições, deve-se:',
    options: ['Retornar função de cleanup', 'Usar useState', 'Chamar forceUpdate', 'Desabilitar StrictMode'],
    answer: 0,
    explanation: 'A função retornada por useEffect é executada no unmount/antes do próximo efeito.',
  },
  {
    id: 6,
    topic: 'TypeScript',
    question: 'Qual padrão permite narrowing seguro por tipo discriminante?',
    options: ['any', 'Discriminated unions', 'Type assertions', 'Non-null assertion'],
    answer: 1,
    explanation: 'Unions com campo discriminante (ex.: type) permitem narrowing via switch/if.',
  },
  {
    id: 7,
    topic: 'DevOps',
    question: 'Para aproveitar cache de build no Docker, deve-se:',
    options: ['Copiar todo o código antes das dependências', 'Instalar dependências antes de copiar código-fonte', 'Usar sempre --no-cache', 'Um único RUN para tudo'],
    answer: 1,
    explanation: 'Camadas de dependências mudam menos; copiar código por último maximiza cache.',
  },
  {
    id: 8,
    topic: 'Banco de Dados',
    question: 'Um índice B-Tree é mais adequado para:',
    options: ['Buscas por igualdade e intervalo', 'Apenas full-text', 'Dados não ordenados', 'Armazenamento de blobs'],
    answer: 0,
    explanation: 'B-Tree suporta buscas por igualdade, intervalo e ordenação eficiente.',
  },
  {
    id: 9,
    topic: 'IA/LLM',
    question: 'RAG (Retrieval-Augmented Generation) combina:',
    options: ['Apenas fine-tuning', 'Busca de contexto + geração por LLM', 'Prompt engineering sem dados', 'Treinamento do zero'],
    answer: 1,
    explanation: 'RAG recupera documentos relevantes e os fornece ao LLM para gerar resposta fundamentada.',
  },
  {
    id: 10,
    topic: 'Segurança',
    question: 'JWT é mais indicado quando se precisa de:',
    options: ['Estado de sessão no servidor', 'Autenticação stateless entre serviços', 'Armazenamento de senhas', 'Cookies HttpOnly obrigatórios'],
    answer: 1,
    explanation: 'JWT permite autenticação stateless, útil em APIs e microsserviços.',
  },
];

export const SUMMARIES: StudySummary[] = [
  {
    id: 1,
    topic: 'Java',
    title: 'Java 17/21 para desenvolvedores',
    content:
      'Foque em records, sealed classes, pattern matching, text blocks e virtual threads (21). Use imutabilidade, Optional e streams com moderação. Prefira APIs modernas (java.time, NIO).',
  },
  {
    id: 2,
    topic: 'Spring Boot',
    title: 'Spring Boot 3 essenciais',
    content:
      'Auto-configuração, starters, profiles, actuator, validação e tratamento de erros. Use @Transactional com cuidado, DTOs, e testes de slice (@WebMvcTest, @DataJpaTest).',
  },
  {
    id: 3,
    topic: 'Arquitetura',
    title: 'Arquitetura limpa e hexagonal',
    content:
      'Separe domínio, aplicação e infraestrutura. Dependências apontam para o domínio. Use portas/adaptadores para DB, mensageria e APIs externas.',
  },
  {
    id: 4,
    topic: 'Frontend',
    title: 'React + TypeScript',
    content:
      'Componentes funcionais, hooks, estado local vs global, fetch com cache, e tipagem forte. Evite any; use discriminated unions e generics.',
  },
  {
    id: 5,
    topic: 'Observabilidade',
    title: 'Logs, métricas e traces',
    content:
      'Estruture logs (correlation id), exponha métricas (Micrometer/Prometheus) e traces (OpenTelemetry). Monitore latência, erros e saturação.',
  },
  {
    id: 6,
    topic: 'IA/LLM',
    title: 'RAG e LLMs em apps',
    content:
      'Chunking, embeddings, vector store, retrieval e grounding. Valide respostas, trate alucinações e proteja dados sensíveis.',
  },
];
