package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudyContentSeedService {

    private final TopicService topicService;
    private final SummaryService summaryService;
    private final FlashcardService flashcardService;
    private final QuestionService questionService;

    public StudyContentSeedService(TopicService topicService,
                                  SummaryService summaryService,
                                  FlashcardService flashcardService,
                                  QuestionService questionService) {
        this.topicService = topicService;
        this.summaryService = summaryService;
        this.flashcardService = flashcardService;
        this.questionService = questionService;
    }

    @jakarta.annotation.PostConstruct
    @Transactional
    public void seedOnStartup() {
        try { seedAll(); } catch (Exception ignored) { }
    }

    @Transactional
    public void seedAll() {
        List<Topic> topics = topicService.findAll();
        if (topics == null) return;
        for (Topic t : topics) {
            seedTopic(t);
        }
    }

    @Transactional
    public void seedTopic(Topic t) {
        if (t == null || t.getName() == null) return;
        String name = t.getName().trim();
        switch (name) {
            case "Fundamentos de computação, redes e internet" -> seedFundamentos(t);
            case "Linguagem de programação e estrutura de código" -> seedLinguagem(t);
            case "Bancos de dados e armazenamento" -> seedBanco(t);
            case "Construção de APIs e comunicação entre serviços" -> seedApis(t);
            case "Autenticação, autorização e segurança" -> seedSeguranca(t);
            case "Testes automatizados" -> seedTestes(t);
            case "Arquitetura de software e sistemas distribuídos" -> seedArquiteturaDist(t);
            case "DevOps, nuvem e observabilidade" -> seedDevops(t);
            case "Java" -> seedJava(t);
            case "Spring Boot" -> seedSpring(t);
            case "Estrutura de Dados" -> seedEstruturas(t);
            case "Arquitetura" -> seedArquitetura(t);
            default -> { }
        }
        seedReading(t);
    }

    private void S(Topic t, String title, String content) {
        List<Summary> existing = summaryService.findAll(t.getId());
        if (existing != null && existing.stream().anyMatch(s -> s.getTitle() != null && s.getTitle().equalsIgnoreCase(title))) return;
        summaryService.create(title, content, t.getId());
    }
    private void F(Topic t, String front, String back) {
        List<Flashcard> existing = flashcardService.findAll();
        if (existing != null && existing.stream().anyMatch(f -> f.getTopic() != null && t.getId() != null && t.getId().equals(f.getTopic().getId()) && f.getFront() != null && f.getFront().equalsIgnoreCase(front))) return;
        flashcardService.create(front, back, t.getId());
    }
    private void Q(Topic t, String text, List<String> opts, int correct, String expl, String cat) {
        List<Question> existing = questionService.findAll(t.getId(), null);
        if (existing != null && existing.stream().anyMatch(q -> q.getText() != null && q.getText().equalsIgnoreCase(text))) return;
        questionService.create(text, opts, correct, expl, cat, t.getId());
    }

    private void seedFundamentos(Topic t) {
        S(t, "Fundamentos de redes e internet (essencial)", "DNS resolve nomes para IPs. HTTP/HTTPS e o protocolo de comunicacao web; HTTPS adiciona TLS. TCP garante entrega ordenada via 3-way handshake; UDP e sem conexao. TLS protege em transito com certificados. Proxy reverso (nginx) roteia/termina TLS. SO gerencia processos, threads, memoria e arquivos. Terminal: ls, cd, grep, find, ps, top. Git: commit, branch, merge, rebase, pull request.");
        S(t, "Guia pratico de redes e internet", "1) Verifique DNS com nslookup/dig. 2) Teste conectividade com curl e ping. 3) Inspecione headers HTTP (curl -I). 4) Valide certificado TLS (openssl s_client). 5) Use proxy reverso para terminar TLS e balancear. 6) Logs de acesso ajudam a diagnosticar. 7) Git: crie branch, commit pequeno, abra PR.");
        S(t, "Checklist de estudo - redes e internet", "- Sei resolver DNS e explicar TTL.\n- Sei diferenca TCP/UDP e quando usar.\n- Sei explicar handshake TLS.\n- Sei configurar proxy reverso basico.\n- Sei comandos basicos de terminal.\n- Sei fluxo Git (branch/merge/PR).");
        F(t, "O que o DNS faz?", "Resolve nomes de dominio (ex.: example.com) para enderecos IP.");
        F(t, "Diferenca HTTP vs HTTPS?", "HTTPS e HTTP sobre TLS, cifrando dados em transito e autenticando o servidor.");
        F(t, "TCP vs UDP?", "TCP e confiavel/ordenado (handshake); UDP e sem conexao, mais rapido, sem garantia.");
        F(t, "O que e um proxy reverso?", "Servidor intermediario que recebe requisicoes e encaminha para backends (ex.: nginx).");
        F(t, "Comando Git para integrar branch?", "git merge (ou pull request) integra mudancas de uma branch em outra.");
        Q(t, "Qual camada do modelo OSI e responsavel pelo roteamento de pacotes?", List.of("Aplicacao", "Transporte", "Rede", "Fisica"), 2, "A camada de Rede (IP) roteia pacotes entre redes.", "Redes");
        Q(t, "O que acontece no 3-way handshake do TCP?", List.of("SYN, SYN-ACK, ACK", "ACK, SYN, FIN", "SYN, ACK, FIN", "CONNECT, HELLO, DONE"), 0, "Cliente envia SYN, servidor responde SYN-ACK, cliente envia ACK.", "Redes");
        Q(t, "Para que serve o TLS?", List.of("Compactar dados", "Cifrar e autenticar comunicacao", "Acelerar DNS", "Balancear carga"), 1, "TLS cifra e autentica a comunicacao em transito.", "Seguranca");
        Q(t, "Qual comando lista processos no Linux?", List.of("ls", "ps", "cd", "grep"), 1, "ps (ou top/htop) lista processos.", "SO");
        Q(t, "O que e um certificado X.509?", List.of("Chave privada", "Documento que vincula chave publica a uma identidade", "Token JWT", "Hash de senha"), 1, "Certificado vincula chave publica a uma identidade, assinado por CA.", "Seguranca");
    }

    private void seedLinguagem(Topic t) {
        S(t, "Linguagem de programacao e codigo (essencial)", "Dominar uma stack principal (Java/TypeScript): tipos, controle de fluxo, colecoes, streams, excecoes, OOP, funcional, concorrencia. SOLID, Clean Code, Design Patterns. Algoritmos e estruturas basicas. Testes. Refatoracao continua.");
        F(t, "Principio S do SOLID?", "Single Responsibility: uma classe tem uma unica razao para mudar.");
        F(t, "O que e imutabilidade?", "Objeto cujo estado nao muda apos criado; facilita concorrencia e raciocinio.");
        F(t, "Stream vs loop?", "Stream e declarativo e pode ser paralelo; loop e imperativo e previsivel.");
        F(t, "Checked vs unchecked exception?", "Checked deve ser declarada/tratada; unchecked (RuntimeException) nao.");
        F(t, "O que e uma interface funcional?", "Interface com um unico metodo abstrato, alvo de lambdas.");
        Q(t, "Qual principio diz 'dependa de abstracoes, nao de implementacoes'?", List.of("SRP", "OCP", "DIP", "ISP"), 2, "Dependency Inversion Principle.", "SOLID");
        Q(t, "Qual padrao cria objetos sem expor logica de instanciacao?", List.of("Singleton", "Factory", "Observer", "Strategy"), 1, "Factory encapsula criacao.", "Patterns");
        Q(t, "Qual complexidade de busca em HashMap (caso medio)?", List.of("O(1)", "O(n)", "O(log n)", "O(n log n)"), 0, "HashMap oferece O(1) medio para get/put.", "Complexidade");
        Q(t, "O que e Clean Code?", List.of("Codigo sem comentarios", "Codigo legivel, simples e manutenivel", "Codigo minificado", "Codigo gerado"), 1, "Codigo facil de ler e manter.", "Clean Code");
        Q(t, "Thread-safety significa:", List.of("Codigo mais rapido", "Seguro para uso concorrente sem corrupcao", "Sem threads", "Apenas sincronizado"), 1, "Comportamento correto sob concorrencia.", "Concorrencia");
    }

    private void seedBanco(Topic t) {
        S(t, "Bancos de dados e armazenamento (essencial)", "SQL: SELECT/JOIN/GROUP BY/WINDOW. Modelagem: normalizacao, chaves, relacionamentos. Indices aceleram leitura e custam escrita. Transacoes ACID e isolamento. NoSQL para casos especificos (doc, chave-valor, grafo). Cache (Redis) para hot data. Busca (Elasticsearch) para full-text.");
        F(t, "O que e um indice?", "Estrutura auxiliar que acelera busca/ordenacao, custando espaco e escrita.");
        F(t, "ACID significa?", "Atomicity, Consistency, Isolation, Durability.");
        F(t, "Normalizacao serve para?", "Reduzir redundancia e anomalias de atualizacao.");
        F(t, "Quando usar NoSQL?", "Quando modelo flexivel/escala horizontal e consistencia eventual sao aceitaveis.");
        F(t, "Para que usar cache?", "Evitar recomputar/buscar dados quentes, reduzindo latencia e carga.");
        Q(t, "Qual JOIN retorna apenas linhas com correspondencia em ambas tabelas?", List.of("LEFT JOIN", "RIGHT JOIN", "INNER JOIN", "FULL JOIN"), 2, "INNER JOIN retorna interseccao.", "SQL");
        Q(t, "Qual nivel de isolamento evita leituras sujas?", List.of("READ UNCOMMITTED", "READ COMMITTED", "SERIALIZABLE", "NONE"), 1, "READ COMMITTED impede dirty reads.", "Transacoes");
        Q(t, "Indice composto (a,b) ajuda query por b sozinho?", List.of("Sim sempre", "Nao, precisa prefixo a", "Apenas com OR", "Apenas em NoSQL"), 1, "Usa prefixo mais a esquerda; query so por b nao usa.", "Indices");
        Q(t, "O que e uma migration?", List.of("Backup", "Script versionado de mudanca de schema", "Cache", "Log"), 1, "Migration versiona alteracoes de schema.", "Modelagem");
        Q(t, "Redis e tipicamente usado como:", List.of("Banco relacional", "Cache/armazenamento em memoria", "Fila de email", "Servidor web"), 1, "Redis e in-memory data store/cache.", "Cache");
    }

    private void seedApis(Topic t) {
        S(t, "Construcao de APIs e comunicacao (essencial)", "REST: recursos, verbos HTTP, status codes, idempotencia. GraphQL: queries flexiveis, schema tipado. gRPC: binario, contratos protobuf, alta performance. WebSockets: comunicacao bidirecional em tempo real. OpenAPI: documentacao/contrato. Webhooks: callbacks assincronos. Filas: desacoplamento e resiliencia. Integracao com LLMs: prompts, contexto, limites.");
        F(t, "Status code para recurso criado?", "201 Created.");
        F(t, "Idempotencia em PUT significa?", "Multiplas chamadas identicas produzem mesmo estado.");
        F(t, "GraphQL resolve over-fetching como?", "Cliente pede apenas campos necessarios.");
        F(t, "gRPC usa qual formato?", "Protocol Buffers (binario).");
        F(t, "Webhook e:", "Callback HTTP enviado por um sistema apos um evento.");
        Q(t, "Qual metodo HTTP e idempotente por padrao para atualizar recurso completo?", List.of("POST", "PATCH", "PUT", "DELETE"), 2, "PUT e idempotente para substituicao completa.", "REST");
        Q(t, "Qual status code indica 'sem conteudo' apos delete?", List.of("200", "201", "204", "404"), 2, "204 No Content.", "REST");
        Q(t, "OpenAPI serve para:", List.of("Compilar codigo", "Documentar e contratar API", "Criptografar", "Balancear carga"), 1, "Documentacao/contrato de API.", "OpenAPI");
        Q(t, "Quando usar fila (message broker)?", List.of("Sempre", "Para desacoplar e processar assincrono", "Apenas logs", "Nunca"), 1, "Desacoplamento e processamento assincrono.", "Mensageria");
        Q(t, "WebSocket e adequado para:", List.of("CRUD simples", "Comunicacao em tempo real bidirecional", "Arquivos estaticos", "DNS"), 1, "Tempo real bidirecional.", "Realtime");
    }

    private void seedSeguranca(Topic t) {
        S(t, "Autenticacao, autorizacao e seguranca (essencial)", "JWT: token assinado com claims e expiracao. OAuth2/OIDC: delegacao de acesso e identidade. RBAC/ABAC: permissoes por papel/atributo. OWASP Top 10: injection, XSS, CSRF, etc. Hashing seguro: bcrypt/argon2. CORS: controle de origens. Rate limiting: protecao contra abuso. Secrets nunca em codigo.");
        F(t, "JWT contem?", "Header, payload (claims) e assinatura.");
        F(t, "OAuth2 e para?", "Delegar acesso a recursos sem compartilhar credenciais.");
        F(t, "OIDC adiciona ao OAuth2:", "Camada de identidade (ID Token).");
        F(t, "Bcrypt e usado para:", "Hash seguro de senhas com salt.");
        F(t, "CORS controla:", "Quais origens podem acessar a API no browser.");
        Q(t, "Qual header carrega o token JWT tipicamente?", List.of("X-Api-Key", "Authorization: Bearer", "Cookie", "X-Auth"), 1, "Authorization: Bearer <token>.", "Auth");
        Q(t, "RBAC significa:", List.of("Role-Based Access Control", "Request-Based", "Rule-Based", "Random"), 0, "Controle de acesso por papeis.", "Autorizacao");
        Q(t, "Qual vulnerabilidade permite injecao de scripts no browser?", List.of("SQL Injection", "XSS", "CSRF", "SSRF"), 1, "Cross-Site Scripting.", "OWASP");
        Q(t, "Rate limiting protege contra:", List.of("SQL injection", "Abuso/brute force/DoS", "XSS", "CSRF"), 1, "Limita requisicoes para evitar abuso.", "Seguranca");
        Q(t, "Onde NAO guardar secrets?", List.of("Vault/secret manager", "Variaveis de ambiente", "Codigo-fonte", "K8s secrets"), 2, "Nunca em codigo-fonte.", "Secrets");
    }

    private void seedTestes(Topic t) {
        S(t, "Testes automatizados (essencial)", "Piramide: muitos unitarios, alguns integracao, poucos E2E. Unitarios isolam logica com mocks. Integracao valida componentes reais (DB). E2E valida fluxo completo. Carga mede desempenho. Mocks/stubs simulam dependencias. TDD: red-green-refactor. BDD: cenarios em linguagem natural. Cobertura e metrica, nao objetivo.");
        F(t, "Piramide de testes:", "Base larga de unitarios, meio integracao, topo E2E.");
        F(t, "Mock serve para:", "Simular dependencia e controlar comportamento.");
        F(t, "TDD ciclo:", "Red (falha) -> Green (passa) -> Refactor.");
        F(t, "Teste de integracao valida:", "Interacao entre componentes reais.");
        F(t, "Cobertura 100% garante:", "Nada; qualidade importa mais que numero.");
        Q(t, "Qual teste e mais rapido e isolado?", List.of("E2E", "Integracao", "Unitario", "Carga"), 2, "Unitario e rapido e isolado.", "Testes");
        Q(t, "Mockito e usado para:", List.of("Compilar", "Criar mocks em Java", "Deploy", "Log"), 1, "Mocks para testes.", "Ferramentas");
        Q(t, "BDD foca em:", List.of("Performance", "Comportamento em linguagem de negocio", "Seguranca", "UI apenas"), 1, "Cenarios de negocio.", "BDD");
        Q(t, "Teste E2E valida:", List.of("Funcao isolada", "Fluxo completo do usuario", "Query SQL", "Compilacao"), 1, "Fluxo ponta a ponta.", "E2E");
        Q(t, "Flaky test e:", List.of("Teste deterministico", "Teste que falha intermitentemente", "Teste rapido", "Teste lento"), 1, "Falha nao deterministica.", "Qualidade");
    }

    private void seedArquiteturaDist(Topic t) {
        S(t, "Arquitetura e sistemas distribuidos (essencial)", "Clean Architecture: dominio independente de frameworks. Hexagonal: ports & adapters. DDD: entidades, agregados, value objects, bounded contexts. Microservicos: autonomia e deploy independente. Mensageria: eventos e filas. Resiliencia: retry, circuit breaker, timeout, bulkhead. CAP: consistencia, disponibilidade, particao (escolha 2).");
        F(t, "Clean Architecture dependencias:", "Apontam para o dominio (centro).");
        F(t, "Hexagonal usa:", "Ports (interfaces) e Adapters (implementacoes).");
        F(t, "Agregado em DDD:", "Cluster de entidades com raiz de consistencia.");
        F(t, "Circuit breaker serve para:", "Evitar cascata de falhas parando chamadas a servico instavel.");
        F(t, "CAP: em particao de rede escolhe-se:", "Consistencia ou disponibilidade.");
        Q(t, "Bounded context e:", List.of("Banco de dados", "Limite de um modelo de dominio", "Servidor", "Thread"), 1, "Fronteira de um modelo de dominio.", "DDD");
        Q(t, "Qual padrao desacopla produtores e consumidores?", List.of("Singleton", "Observer/Event", "Factory", "Builder"), 1, "Eventos/mensageria.", "Mensageria");
        Q(t, "Microservicos exigem:", List.of("Banco compartilhado", "Autonomia e observabilidade", "Codigo monolitico", "Deploy manual"), 1, "Autonomia + observabilidade.", "Microservicos");
        Q(t, "Idempotencia em consumidor de fila evita:", List.of("Duplicacao de efeito", "Latencia", "Logs", "Memoria"), 0, "Evita processar duplicado com efeito duplo.", "Resiliencia");
        Q(t, "Timeout serve para:", List.of("Aumentar throughput", "Evitar espera infinita", "Criptografar", "Cachear"), 1, "Limita tempo de espera.", "Resiliencia");
    }

    private void seedDevops(Topic t) {
        S(t, "DevOps, nuvem e observabilidade (essencial)", "Docker: imagens e containers imutaveis. Kubernetes: orquestracao, pods, services, deployments. CI/CD: build/test/deploy automatizado. Cloud: IaaS/PaaS/SaaS. Observabilidade: logs (estruturados), metricas (Prometheus), tracing (OpenTelemetry). Health checks e readiness/liveness. Infra as Code.");
        F(t, "Docker image vs container?", "Image e template imutavel; container e instancia em execucao.");
        F(t, "Kubernetes Service serve para:", "Expor e balancear pods.");
        F(t, "CI vs CD?", "CI integra/testa continuamente; CD entrega/deploy continuo.");
        F(t, "Liveness probe:", "Verifica se o processo esta vivo (reinicia se falhar).");
        F(t, "Readiness probe:", "Verifica se pode receber trafego.");
        Q(t, "Qual arquivo define imagem Docker?", List.of("pom.xml", "Dockerfile", "application.yml", "package.json"), 1, "Dockerfile.", "Docker");
        Q(t, "OpenTelemetry fornece:", List.of("Banco de dados", "Traces/metricas/logs padronizados", "Compilador", "Cache"), 1, "Telemetria padronizada.", "Observabilidade");
        Q(t, "Logs estruturados facilitam:", List.of("Compilacao", "Busca e correlacao", "Criptografia", "Deploy"), 1, "Busca/agregacao.", "Logs");
        Q(t, "IaC significa:", List.of("Infra as Code", "Internet as Cloud", "Integration as Code", "Image as Container"), 0, "Infraestrutura como codigo.", "Cloud");
        Q(t, "Horizontal scaling significa:", List.of("Aumentar CPU de uma maquina", "Adicionar mais instancias", "Compilar mais rapido", "Mais memoria"), 1, "Mais instancias.", "Escalabilidade");
    }

    private void seedJava(Topic t) {
        S(t, "Java moderno (essencial)", "Records para DTOs imutaveis. Sealed classes para hierarquias controladas. Pattern matching (instanceof/switch). Text blocks. Virtual threads (Java 21) para concorrencia leve. Streams e Optional. Concorrencia: ExecutorService, CompletableFuture. Garbage collection e memoria.");
        F(t, "Record e:", "Classe imutavel com componentes, equals/hashCode/toString gerados.");
        F(t, "Sealed class:", "Restringe quais classes podem estender/implementar.");
        F(t, "Virtual thread:", "Thread leve gerenciada pela JVM para alta concorrencia.");
        F(t, "Optional serve para:", "Representar valor possivelmente ausente, evitando null.");
        F(t, "Text block:", "String multilinha com \"\"\".");
        Q(t, "Qual recurso Java 21 e ideal para muitas tarefas bloqueantes?", List.of("Virtual threads", "GraalVM", "Records", "Sealed"), 0, "Virtual threads.", "Java21");
        Q(t, "Pattern matching em switch melhora:", List.of("Performance de GC", "Legibilidade de condicionais por tipo", "Seguranca", "Compilacao"), 1, "Condicionais por tipo mais claras.", "Java");
        Q(t, "Stream.parallel() pode:", List.of("Sempre acelerar", "Ajudar em CPU-bound, mas cuidado com estado compartilhado", "Criptografar", "Persistir"), 1, "Pode ajudar mas exige cuidado.", "Concorrencia");
        Q(t, "Record pode ser mutavel?", List.of("Sim", "Nao, componentes sao final", "Apenas com setter", "Depende da JVM"), 1, "Componentes final.", "Records");
        Q(t, "CompletableFuture permite:", List.of("Apenas sync", "Composicao assincrona de tarefas", "GC manual", "JDBC direto"), 1, "Composicao assincrona.", "Concorrencia");
    }

    private void seedSpring(Topic t) {
        S(t, "Spring Boot essencial", "Auto-configuracao baseada em classpath. Starters agrupam dependencias. Profiles para ambientes. Actuator para health/metrics. JPA/Hibernate para persistencia. REST controllers. Validacao (Bean Validation). Tratamento de erros global. Seguranca com Spring Security. Properties/YAML para config.");
        F(t, "Auto-configuracao:", "Configura beans automaticamente conforme dependencias presentes.");
        F(t, "Starter:", "Dependencia agregadora para uma funcionalidade.");
        F(t, "Actuator:", "Endpoints de health, metrics, info.");
        F(t, "Profile:", "Configuracao por ambiente (dev/prod).");
        F(t, "JpaRepository:", "Interface com CRUD e queries derivadas.");
        Q(t, "Qual anotacao marca classe de configuracao?", List.of("@Service", "@Configuration", "@Component", "@Bean"), 1, "@Configuration.", "Spring");
        Q(t, "Para expor health endpoint, use:", List.of("spring-boot-starter-web", "spring-boot-starter-actuator", "spring-boot-starter-data-jpa", "spring-boot-starter-mail"), 1, "Actuator.", "Actuator");
        Q(t, "Transactional em metodo de service garante:", List.of("Async", "Transacao de banco", "Cache", "Retry"), 1, "Transacao.", "JPA");
        Q(t, "Bean Validation usa anotacoes como:", List.of("@NotNull, @Size", "@Autowired", "@RequestMapping", "@Entity"), 0, "Bean Validation.", "Validacao");
        Q(t, "application.properties define:", List.of("Apenas beans", "Configuracao externa da app", "Codigo Java", "Testes"), 1, "Config externa.", "Config");
    }

    private void seedEstruturas(Topic t) {
        S(t, "Estruturas de dados (essencial)", "Arrays: acesso O(1), insercao O(n). LinkedList: insercao O(1) em extremos. HashMap: O(1) medio. TreeSet/TreeMap: O(log n) ordenado. Heap/PriorityQueue: fila de prioridade. Stack/Queue para LIFO/FIFO. Grafos: BFS/DFS. Arvores: BST, AVL. Big-O para comparar algoritmos.");
        F(t, "HashMap complexidade media get/put?", "O(1).");
        F(t, "TreeMap complexidade?", "O(log n) e ordenado.");
        F(t, "Fila (Queue) segue:", "FIFO.");
        F(t, "Pilha (Stack) segue:", "LIFO.");
        F(t, "Heap e usado para:", "Fila de prioridade e heapsort.");
        Q(t, "Busca binaria em array ordenado:", List.of("O(n)", "O(log n)", "O(1)", "O(n log n)"), 1, "O(log n).", "Algoritmos");
        Q(t, "Qual estrutura e ideal para cache LRU?", List.of("Array", "HashMap + LinkedList", "Stack", "TreeSet"), 1, "HashMap + lista duplamente ligada.", "Estruturas");
        Q(t, "DFS usa tipicamente:", List.of("Fila", "Pilha/recursao", "Heap", "Hash"), 1, "Pilha/recursao.", "Grafos");
        Q(t, "BFS usa:", List.of("Pilha", "Fila", "Heap", "Arvore"), 1, "Fila.", "Grafos");
        Q(t, "Pior caso HashMap (colisoes):", List.of("O(1)", "O(log n)", "O(n)", "O(n^2)"), 2, "O(n) com colisoes.", "Complexidade");
    }

    private void seedArquitetura(Topic t) {
        S(t, "Arquitetura de software (essencial)", "Separe dominio, aplicacao e infraestrutura. Dependencias apontam para o dominio. Interfaces definem contratos. Evite acoplamento a frameworks no dominio. Testabilidade e manutenibilidade. Padrões: Repository, Service, Factory, Strategy, Observer. Documente decisoes (ADR).");
        F(t, "Inversao de dependencia:", "Modulos de alto nivel nao dependem de baixo nivel; ambos dependem de abstracoes.");
        F(t, "Repository pattern:", "Abstrai persistencia do dominio.");
        F(t, "ADR:", "Architecture Decision Record documenta decisoes.");
        F(t, "Acoplamento alto causa:", "Dificuldade de mudanca e teste.");
        F(t, "Coesao alta significa:", "Classe faz uma coisa bem.");
        Q(t, "Qual principio SOLID trata de extensao sem modificacao?", List.of("SRP", "OCP", "LSP", "ISP"), 1, "Open/Closed Principle.", "SOLID");
        Q(t, "Camada de dominio deve:", List.of("Depender de JPA", "Ser independente de frameworks", "Conter controllers", "Acessar HTTP"), 1, "Independente de frameworks.", "Arquitetura");
        Q(t, "Strategy pattern permite:", List.of("Criar objetos", "Trocar algoritmo em runtime", "Persistir", "Logar"), 1, "Trocar algoritmo.", "Patterns");
        Q(t, "Testabilidade melhora com:", List.of("Acoplamento alto", "Dependencias injetadas", "Classes gigantes", "Estado global"), 1, "Injecao de dependencias.", "Qualidade");
        Q(t, "Separacao de responsabilidades evita:", List.of("Modularidade", "God classes", "Testes", "Reuso"), 1, "Classes que fazem tudo.", "Design");
    }

    private void seedReading(Topic t) {
        String name = t.getName();
        S(t, "Guia de estudo - " + name, "Objetivo: dominar " + name + " de forma pratica. Passos: 1) Leia os conceitos essenciais. 2) Implemente um exemplo minimo. 3) Varie parametros e observe. 4) Escreva testes. 5) Refatore. 6) Documente decisoes. 7) Revisite em 7 dias (repeticao espacada).");
        S(t, "Exemplos praticos - " + name, "Exercicio 1: reproduza o conceito em um projeto pequeno. Exercicio 2: cause um erro comum e corrija. Exercicio 3: otimize (performance/legibilidade). Exercicio 4: explique para outra pessoa (Feynman). Exercicio 5: registre metricas de tempo e acerto.");
        S(t, "Referencias e aprofundamento - " + name, "Consulte documentacao oficial, RFCs quando aplicavel, e livros de referencia. Prefira fontes primarias. Mantenha notas com links e datas. Atualize o resumo apos cada leitura.");
        S(t, "Checklist de leitura - " + name, "- Li o resumo essencial.\n- Implementei exemplo minimo.\n- Escrevi testes.\n- Revisei erros comuns.\n- Documentei decisoes.\n- Agendei revisao.");
    }
}
