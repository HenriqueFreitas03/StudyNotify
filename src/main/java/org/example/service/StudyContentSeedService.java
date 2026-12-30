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
    private final ExerciseService exerciseService;
    private final CuratedContentSeedService curatedContentSeedService;
    private final ContentSeedWriter writer;

    public StudyContentSeedService(TopicService topicService,
                                   SummaryService summaryService,
                                   FlashcardService flashcardService,
                                   QuestionService questionService,
                                   ExerciseService exerciseService,
                                   CuratedContentSeedService curatedContentSeedService,
                                   ContentSeedWriter writer) {
        this.topicService = topicService;
        this.summaryService = summaryService;
        this.flashcardService = flashcardService;
        this.questionService = questionService;
        this.exerciseService = exerciseService;
        this.curatedContentSeedService = curatedContentSeedService;
        this.writer = writer;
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
        List<Topic> ordered = new java.util.ArrayList<>(topics);
        ordered.sort(java.util.Comparator
                .comparingInt((Topic t) -> gapScore(t)).reversed()
                .thenComparingLong(t -> contentTotal(t)));
        for (Topic t : ordered) {
            seedTopic(t);
        }
    }

    private int gapScore(Topic t) {
        if (t == null || t.getId() == null) return 0;
        int score = 0;
        long questions = questionService.findAll(t.getId(), null).size();
        long cards = flashcardService.findAll(t.getId()).size();
        long summaries = summaryService.findAll(t.getId()).size();
        long exercises = exerciseService.findAll(t.getId(), null).size();
        if (questions < 15) score++;
        if (cards < 10) score++;
        if (summaries < 1) score++;
        if (exercises < 3) score++;
        return score;
    }

    private long contentTotal(Topic t) {
        if (t == null || t.getId() == null) return 0;
        return questionService.findAll(t.getId(), null).size()
                + flashcardService.findAll(t.getId()).size()
                + summaryService.findAll(t.getId()).size()
                + exerciseService.findAll(t.getId(), null).size();
    }

    @Transactional
    public void seedTopic(Topic t) {
        if (t == null || t.getName() == null) return;
        // Etapa M1: somente os 12 topicos macro recebem seed; nos do roadmap usam catalogo proprio (M2).
        if (!MacroTopics.isMacroName(t.getName())) return;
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
        curatedContentSeedService.seedTopic(t);
    }

    private void S(Topic t, String title, String content) {
        List<Summary> existing = summaryService.findAll(t.getId());
        if (existing != null && existing.stream().anyMatch(s -> s.getTitle() != null && s.getTitle().equalsIgnoreCase(title))) return;
        summaryService.create(title, content, t.getId());
    }
    private void F(Topic t, String front, String back) {
        List<Flashcard> existing = flashcardService.findAll();
        if (existing != null && existing.stream().anyMatch(f -> f.getTopic() != null && t.getId() != null && t.getId().equals(f.getTopic().getId()) && f.getFront() != null && f.getFront().equalsIgnoreCase(front))) return;
        writer.createFlashcard(front, back, t.getId());
    }
    private void Q(Topic t, String text, List<String> opts, int correct, String expl, String cat) {
        List<Question> existing = questionService.findAll(t.getId(), null);
        if (existing != null && existing.stream().anyMatch(q -> q.getText() != null && q.getText().equalsIgnoreCase(text))) return;
        writer.createQuestion(text, opts, correct, expl, cat, t.getId());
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
        S(t, "HTTP e Web (MDN Web Docs)", "HTTP e protocolo de aplicacao para transferencia de documentos (HTML). Requisicao: metodo (GET/POST/PUT/DELETE/PATCH), URI, headers, body. Resposta: status code, headers, body. Metodos idempotentes (GET, PUT, DELETE). Headers comuns: Content-Type, Authorization, Cache-Control. Status: 2xx sucesso, 3xx redirecionamento, 4xx erro cliente, 5xx erro servidor. HTTPS adiciona TLS. Consulte MDN Web Docs para detalhes de metodos, headers e status.");
        F(t, "Quais sao os metodos HTTP mais comuns?", "GET, POST, PUT, PATCH, DELETE.");
        F(t, "O que indica status 404?", "Recurso nao encontrado no servidor.");
        Q(t, "Qual metodo HTTP e tipicamente usado para criar um recurso?", List.of("GET", "POST", "PUT", "DELETE"), 1, "POST cria recurso; PUT substitui.", "HTTP");
        S(t, "DNS e redes (Cloudflare Learning)", "DNS traduz nomes de dominio (example.com) para IPs. Processo: resolver recursivo consulta root, TLD e servidor autoritativo. Registros: A (IPv4), AAAA (IPv6), CNAME (alias), MX (email), TXT. TTL controla cache. Tráfego: pacotes IP roteados por BGP; TCP garante entrega. HTTPS/TLS protege em transito. Veja Cloudflare Learning para guias de DNS e redes.");
        F(t, "O que e TTL no DNS?", "Tempo de vida do registro em cache antes de nova consulta.");
        Q(t, "Qual registro DNS mapeia nome para IPv4?", List.of("AAAA", "CNAME", "A", "MX"), 2, "Registro A mapeia para IPv4.", "DNS");
        S(t, "Git e controle de versao (Pro Git)", "Git e sistema de controle de versao distribuido. Conceitos: working tree, staging area (index), repository. Comandos: git init, clone, add, commit, status, log, diff. Branches: git branch, checkout/switch, merge, rebase. Remotos: fetch, pull, push. Resolucao de conflitos. Boas praticas: commits pequenos, mensagens claras, branches por feature. Consulte Pro Git (git-scm.com/book).");
        F(t, "O que e rebase?", "Reaplica commits de uma branch sobre outra, reescrevendo historico.");
        F(t, "Diferenca merge vs rebase?", "Merge cria commit de juncao; rebase reaplica commits linearmente.");
        Q(t, "Qual comando integra mudancas de uma branch em outra criando merge commit?", List.of("git rebase", "git merge", "git fetch", "git pull"), 1, "git merge cria commit de merge.", "Git");
        S(t, "Hospedagem de codigo (GitHub Docs)", "Fluxo colaborativo: fork/clone, branch, commit, push, Pull Request, code review, merge. Issues e projects para gestao. Protecao de branch, required reviews, CI checks. GitHub Actions para automacao. Consulte GitHub Docs para fluxos de PR e revisao.");
        F(t, "O que e um Pull Request?", "Proposta de integracao de mudancas com revisao e discussao.");
        Q(t, "Qual fluxo e recomendado para contribuir em projeto open source?", List.of("Commit direto em main", "Fork + branch + PR", "Push sem branch", "Email patch"), 1, "Fork, branch feature, PR.", "GitHub");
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
        S(t, "Java Core e POO (Oracle Docs)", "Java e linguagem orientada a objetos. Conceitos: classes, objetos, heranca, polimorfismo, encapsulamento, abstracao. Interfaces e classes abstratas. Generics, colecoes (List/Set/Map), Streams API, lambdas, Optional. Excecoes checked/unchecked. Modulos (JPMS). Consulte a Documentacao Oficial do Java (Oracle) para especificacao da linguagem e APIs.");
        F(t, "O que e polimorfismo?", "Capacidade de tratar objetos de tipos diferentes de forma uniforme via supertipo.");
        F(t, "Streams API serve para?", "Processar colecoes de forma declarativa e funcional.");
        Q(t, "Qual interface funcional representa funcao que recebe T e retorna R?", List.of("Consumer", "Supplier", "Function", "Predicate"), 2, "Function<T,R>.", "Java");
        S(t, "Concorrencia e Virtual Threads (Dev.java)", "JVM gerencia memoria (heap, stack, metaspace). Threads tradicionais (platform threads) mapeiam para threads do SO. Virtual threads (Java 21) sao leves, gerenciadas pela JVM, ideais para tarefas bloqueantes (I/O). ExecutorService, CompletableFuture, sincronizacao. Cuidado com pinning (synchronized). Consulte guias do Dev.java.");
        F(t, "O que e uma virtual thread?", "Thread leve gerenciada pela JVM para alta concorrencia.");
        Q(t, "Virtual threads sao mais indicadas para:", List.of("CPU-bound pesado", "Muitas tarefas bloqueantes de I/O", "Renderizacao 3D", "Criptografia"), 1, "I/O bloqueante em escala.", "Concorrencia");
        S(t, "Gerenciadores de dependencias (Maven/Gradle)", "Maven: pom.xml, ciclo de vida (compile, test, package), plugins, repositorios. Gradle: build.gradle (Groovy/Kotlin DSL), tasks, incremental builds. Ambos gerenciam dependencias transitivas. Estruture projetos em modulos. Consulte Apache Maven e Gradle docs.");
        F(t, "O que e um starter no Spring Boot?", "Dependencia agregadora que traz auto-configuracao.");
        Q(t, "Qual arquivo define dependencias no Maven?", List.of("build.gradle", "pom.xml", "settings.gradle", "package.json"), 1, "pom.xml.", "Build");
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
        S(t, "Bancos relacionais e SQL (PostgreSQL Docs)", "Modelagem: entidades, relacionamentos 1:N, N:N, chaves primarias/estrangeiras. Normalizacao (1NF-3NF). Indices B-tree/hash para acelerar consultas. Transacoes ACID e niveis de isolamento. SQL avancado: JOINs, agregacoes, window functions, CTEs. Consulte a documentacao do PostgreSQL.");
        F(t, "O que e uma window function?", "Calcula valor sobre conjunto de linhas relacionadas sem agrupar tudo.");
        Q(t, "Qual nivel de isolamento evita phantom reads?", List.of("READ COMMITTED", "REPEATABLE READ", "SERIALIZABLE", "READ UNCOMMITTED"), 2, "SERIALIZABLE impede phantom reads.", "Transacoes");
        S(t, "Acesso a dados e ORM (Spring Data JPA/Hibernate)", "Entidades JPA com @Entity, @Id, @GeneratedValue. Relacionamentos @OneToMany/@ManyToOne/@ManyToMany. Repositorios Spring Data (JpaRepository, query methods). Hibernate gerencia persistencia, lazy loading, cache de primeiro nivel. Migrations com Flyway/Liquibase. Consulte Spring Data JPA e Hibernate ORM.");
        F(t, "O que e lazy loading?", "Carrega associacoes apenas quando acessadas.");
        Q(t, "Qual anotacao marca entidade JPA?", List.of("@Service", "@Entity", "@Repository", "@Component"), 1, "@Entity.", "JPA");
        S(t, "Bancos NoSQL (MongoDB Manual)", "MongoDB armazena documentos BSON flexiveis. Modelagem por agregacao/embedding vs referencing. Indices, sharding, replicacao. Consultas com aggregation pipeline. Use para dados nao estruturados/semiestruturados. Consulte MongoDB Manual.");
        F(t, "Quando preferir embedding em MongoDB?", "Quando dados sao lidos juntos e atualizados juntos.");
        Q(t, "MongoDB e classificado como:", List.of("Relacional", "Document store", "Grafo", "Chave-valor puro"), 1, "Document store.", "NoSQL");
        S(t, "Cache em memoria (Redis Docs)", "Redis e data store in-memory com estruturas (strings, hashes, lists, sets, sorted sets). Use para cache de consultas frequentes, sessoes, rate limiting, filas leves. TTL para expiracao. Persistencia opcional (RDB/AOF). Consulte Redis Docs.");
        F(t, "O que e TTL no Redis?", "Tempo de expiracao de uma chave.");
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
        S(t, "APIs RESTful e documentacao (OpenAPI/Swagger)", "Padronize recursos, rotas, verbos HTTP, DTOs, validacoes (Bean Validation) e tratamento de erros. Gere contrato interativo com OpenAPI/Swagger (springdoc-openapi). Versionamento de API. Paginacao e filtros. Consulte especificacao OpenAPI e Swagger.");
        F(t, "O que e OpenAPI?", "Especificacao para descrever APIs REST de forma padronizada.");
        Q(t, "Qual anotacao Spring valida campos de DTO?", List.of("@Valid", "@Autowired", "@RequestMapping", "@Entity"), 0, "@Valid dispara Bean Validation.", "Validacao");
        S(t, "Comunicacao assincrona (Kafka/RabbitMQ)", "Desacople servicos publicando eventos em topicos/filas. Kafka: log distribuido, alto throughput, particionamento, consumer groups. RabbitMQ: broker AMQP com exchanges/queues. Garanta idempotencia, ordering quando necessario, retry e DLQ. Consulte docs do Apache Kafka e RabbitMQ.");
        F(t, "O que e um consumer group no Kafka?", "Conjunto de consumidores que compartilham particoes de um topico.");
        Q(t, "Qual padrao evita processar evento duplicado com efeito duplo?", List.of("Retry infinito", "Idempotencia no consumidor", "Logs", "Cache"), 1, "Consumidor idempotente.", "Mensageria");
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
        S(t, "Controle de acesso (Spring Security)", "Spring Security fornece autenticacao e autorizacao. Configure SecurityFilterChain, UserDetailsService, PasswordEncoder (bcrypt). Proteja endpoints por roles/authorities. CSRF, CORS, headers de seguranca. OAuth2/OIDC client/resource server. Consulte Spring Security docs.");
        F(t, "O que e PasswordEncoder?", "Componente que hash/verifica senhas de forma segura.");
        Q(t, "Qual encoder e recomendado para senhas?", List.of("MD5", "SHA-1", "bcrypt", "Base64"), 2, "bcrypt (ou argon2).", "Seguranca");
        S(t, "Tokens e padroes (JWT.io / OAuth 2.0)", "JWT: header.payload.signature, claims, expiracao, validacao de assinatura. OAuth 2.0: fluxos (authorization code, client credentials), tokens de acesso/refresh, scopes. OIDC adiciona ID token. Consulte JWT.io e RFC 6749.");
        F(t, "O que e um refresh token?", "Token de longa duracao usado para obter novo access token.");
        Q(t, "Qual fluxo OAuth2 e recomendado para apps web com backend?", List.of("Implicit", "Resource Owner Password", "Authorization Code + PKCE", "Client Credentials"), 2, "Authorization Code + PKCE.", "OAuth2");
        S(t, "Boas praticas de seguranca (OWASP Top Ten)", "OWASP Top 10: injection, broken auth, sensitive data exposure, XXE, broken access control, misconfig, XSS, insecure deserialization, components with known vulns, insufficient logging. Mitigue com validacao, prepared statements, CSP, least privilege, updates. Consulte OWASP Top Ten.");
        F(t, "O que e XSS?", "Injecao de scripts maliciosos em paginas web.");
        Q(t, "Qual pratica mitiga SQL injection?", List.of("Concatenar strings", "Prepared statements/ORM", "Desabilitar logs", "Usar MD5"), 1, "Queries parametrizadas.", "OWASP");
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
        S(t, "Testes unitarios (JUnit 5 e Mockito)", "JUnit 5: @Test, @BeforeEach, @ParameterizedTest, assertions. Mockito: @Mock, @InjectMocks, when/then, verify. Teste logica isolada com dependencias mockadas. Evite testar implementacao; teste comportamento. Consulte JUnit 5 User Guide e Mockito docs.");
        F(t, "O que e @ParameterizedTest?", "Executa mesmo teste com multiplos conjuntos de dados.");
        Q(t, "Qual ferramenta cria mocks em Java?", List.of("JUnit", "Mockito", "Maven", "Docker"), 1, "Mockito.", "Testes");
        S(t, "Testes de integracao (Testcontainers)", "Testcontainers sobe containers reais (PostgreSQL, Redis, Kafka) durante testes. Use @Container e @DynamicPropertySource. Valida integracao com DB/servicos reais. Mais lentos que unitarios, mas confiaveis. Consulte Testcontainers docs.");
        F(t, "Por que usar Testcontainers?", "Testar contra servicos reais em containers efemeros.");
        Q(t, "Testcontainers e mais adequado para:", List.of("Testes unitarios puros", "Testes de integracao com DB", "Compilacao", "Lint"), 1, "Integracao com DB/servicos.", "Testes");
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
        S(t, "Sistemas distribuidos e microsservicos (Microservices.io)", "Padroes: API gateway, service discovery, circuit breaker, saga, CQRS, event sourcing, database per service. Consistencia eventual, idempotencia, retries. Observabilidade (logs, metricas, tracing). Consulte Microservices.io e Martin Fowler.");
        F(t, "O que e CQRS?", "Separa modelo de leitura e escrita para otimizar cada um.");
        Q(t, "Qual padrao coordena transacao distribuida entre servicos?", List.of("2PC", "Saga", "Singleton", "Factory"), 1, "Saga.", "Microsservicos");
        S(t, "Arquitetura limpa (Refactoring Guru)", "Separe dominio, aplicacao e infraestrutura. Dependencias apontam para o dominio. Use interfaces (ports) e adaptadores. Facilita testes e evolucao. Consulte Refactoring Guru e Clean Architecture.");
        F(t, "O que e um port em arquitetura hexagonal?", "Interface que define contrato com o mundo externo.");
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
        S(t, "Containerizacao (Docker Docs)", "Docker empacota app e dependencias em imagem imutavel. Conceitos: Dockerfile, image, container, registry, volumes, networks. Compose para ambientes locais. Boas praticas: imagens pequenas, multi-stage build, .dockerignore. Consulte Docker Docs.");
        F(t, "O que e multi-stage build?", "Usa multiplas etapas no Dockerfile para reduzir tamanho final.");
        S(t, "CI/CD (GitHub Actions)", "Automatize build, testes e deploy com workflows YAML. Triggers (push, PR), jobs, steps, runners. Cache de dependencias. Secrets para credenciais. Deploy condicional. Consulte GitHub Actions docs.");
        F(t, "O que e um workflow?", "Processo automatizado definido em YAML no repositorio.");
        Q(t, "GitHub Actions roda em:", List.of("Apenas local", "Runners hospedados/proprios", "Browser", "JVM"), 1, "Runners.", "CI/CD");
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
        S(t, "Ecossistema Spring (Spring Boot Docs)", "Spring Boot simplifica criacao de apps com auto-configuracao, starters e embedded server. Injecao de dependencias via @Component/@Service/@Repository/@Controller. Configuracao por profiles. Actuator para health/metrics. Integracao com JPA, Security, Web. Consulte Spring Boot reference documentation.");
        F(t, "O que e auto-configuracao?", "Configura beans automaticamente conforme dependencias presentes no classpath.");
        Q(t, "Qual anotacao combina @Configuration e auto-config?", List.of("@SpringBootApplication", "@Service", "@Repository", "@Bean"), 0, "@SpringBootApplication.", "Spring");
        S(t, "Frameworks web e APIs (Spring MVC)", "Spring MVC: controllers, request mapping, DTOs, validacao, exception handlers globais. Filtros e interceptors. Seguranca com Spring Security. Documentacao OpenAPI. Testes com MockMvc. Consulte Spring Framework docs.");
        F(t, "O que e um DispatcherServlet?", "Front controller que roteia requisicoes HTTP para handlers.");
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
        S(t, "Arquitetura e padroes (Refactoring Guru / Microservices.io)", "Principios SOLID: SRP, OCP, LSP, ISP, DIP. Padroes de projeto: Factory, Strategy, Observer, Builder, Adapter, Decorator. Microsservicos: bounded contexts, API gateway, service discovery, saga, CQRS, event sourcing. Consulte Refactoring Guru e Microservices.io.");
        F(t, "O que e o principio OCP?", "Aberto para extensao, fechado para modificacao.");
        Q(t, "Qual padrao permite trocar algoritmo em runtime?", List.of("Singleton", "Factory", "Strategy", "Builder"), 2, "Strategy.", "Patterns");
        S(t, "Microsservicos e resiliencia", "Microsservicos exigem observabilidade, deploy independente, contratos versionados. Resiliencia: retry com backoff, circuit breaker, timeout, bulkhead, fallback. Comunicacao sincrona (REST/gRPC) vs assincrona (eventos). Consulte Microservices.io.");
        F(t, "O que e um circuit breaker?", "Mecanismo que interrompe chamadas a servico instavel para evitar cascata.");
        Q(t, "Qual padrao desacopla produtores e consumidores?", List.of("Singleton", "Observer/Event", "Factory", "Builder"), 1, "Eventos/mensageria.", "Arquitetura");
    }

    private void seedReading(Topic t) {
        String name = t.getName();
        S(t, "Guia de estudo - " + name, "Objetivo: dominar " + name + " de forma pratica. Passos: 1) Leia os conceitos essenciais. 2) Implemente um exemplo minimo. 3) Varie parametros e observe. 4) Escreva testes. 5) Refatore. 6) Documente decisoes. 7) Revisite em 7 dias (repeticao espacada).");
        S(t, "Exemplos praticos - " + name, "Exercicio 1: reproduza o conceito em um projeto pequeno. Exercicio 2: cause um erro comum e corrija. Exercicio 3: otimize (performance/legibilidade). Exercicio 4: explique para outra pessoa (Feynman). Exercicio 5: registre metricas de tempo e acerto.");
        S(t, "Referencias e aprofundamento - " + name, "Consulte documentacao oficial, RFCs quando aplicavel, e livros de referencia. Prefira fontes primarias. Mantenha notas com links e datas. Atualize o resumo apos cada leitura.");
        S(t, "Checklist de leitura - " + name, "- Li o resumo essencial.\n- Implementei exemplo minimo.\n- Escrevi testes.\n- Revisei erros comuns.\n- Documentei decisoes.\n- Agendei revisao.");
    }
}
