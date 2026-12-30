package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Topic;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Map.entry;

@Service
public class CuratedContentSeedService {

    static final Map<String, String[][]> FACTS = Map.ofEntries(
            entry("Fundamentos de computação, redes e internet", new String[][]{
                    {"Redes", "O que faz um servidor DNS?", "Traduz nomes de domínio em endereços IP e informa o TTL do registro.", "EASY"},
                    {"HTTP", "O que indica o status HTTP 503?", "Indica que o serviço está temporariamente indisponível, por sobrecarga ou manutenção.", "EASY"},
                    {"HTTP", "Qual a diferença entre cookie e sessão?", "O cookie é armazenado no cliente; a sessão mantém o estado no servidor e normalmente é referenciada por um cookie de ID.", "MEDIUM"},
                    {"Redes", "Para que serve o protocolo TCP?", "Garante entrega confiável e ordenada com handshake, retransmissão e controle de fluxo.", "EASY"},
                    {"TLS", "O que é validado em um certificado TLS?", "A cadeia de confiança até uma autoridade certificadora, a validade e o nome do host.", "MEDIUM"},
                    {"Git", "Como desfazer um commit local sem perder as alterações?", "Com git reset --soft HEAD~1 o commit sai do histórico e as mudanças permanecem no índice.", "HARD"},
                    {"Sistemas operacionais", "O que é um processo?", "É uma instância de um programa em execução, com memória, estado e identificador próprios.", "EASY"},
                    {"Linux", "O que faz o comando grep?", "Filtra linhas de texto que casam com um padrão informado.", "EASY"},
                    {"Proxy", "Qual a função de um proxy reverso?", "Recebe requisições dos clientes e as encaminha para backends, podendo terminar TLS e balancear carga.", "MEDIUM"},
                    {"Segurança", "O que é um ataque man-in-the-middle?", "É a interceptação secreta da comunicação entre duas partes, normalmente para ler ou alterar dados.", "HARD"}
            }),
            entry("Linguagem de programação e estrutura de código", new String[][]{
                    {"Fundamentos", "O que é uma variável?", "É um nome associado a um valor que pode ser lido e alterado durante a execução.", "EASY"},
                    {"Compilação", "Qual a diferença entre compilar e interpretar?", "Compilar gera código executável antes da execução; interpretar traduz instruções enquanto o programa roda.", "EASY"},
                    {"Abstração", "O que é um tipo abstrato de dados?", "É uma estrutura definida pelos seus comportamentos, escondendo os detalhes de implementação.", "MEDIUM"},
                    {"Controle de fluxo", "Como funciona um laço for?", "Ele repete um bloco enquanto uma condição for verdadeira, com inicialização, condição e atualização.", "EASY"},
                    {"Recursão", "O que caracteriza uma função recursiva?", "Ela chama a si própria para resolver subproblemas e precisa de um caso base para terminar.", "MEDIUM"},
                    {"Imutabilidade", "O que significa imutabilidade?", "Significa que o estado de um objeto não pode mudar depois de criado, reduzindo efeitos colaterais.", "MEDIUM"},
                    {"Exceções", "O que é uma exceção checked?", "É uma exceção que o compilador obriga a tratar ou declarar, indicando uma condição recuperável.", "HARD"},
                    {"Memória", "O que faz um coletor de lixo?", "Libera automaticamente objetos que não são mais alcançáveis pela aplicação.", "MEDIUM"},
                    {"POO", "O que é polimorfismo?", "É a capacidade de tratar objetos de tipos diferentes pela mesma interface, com comportamentos específicos.", "MEDIUM"},
                    {"Funções", "O que é uma função pura?", "É uma função que depende apenas dos argumentos e não produz efeitos colaterais observáveis.", "HARD"}
            }),
            entry("Bancos de dados e armazenamento", new String[][]{
                    {"SQL", "O que faz uma chave primária?", "Identifica cada linha de uma tabela de forma única e não nula.", "EASY"},
                    {"Modelagem", "Para que serve uma chave estrangeira?", "Garante a integridade referencial entre tabelas, impedindo referências inválidas.", "EASY"},
                    {"Índices", "Como um índice acelera uma consulta?", "Ele mapeia valores de colunas para localizações físicas, evitando varredura completa da tabela.", "MEDIUM"},
                    {"Transações", "O que significa ACID?", "Atomicidade, Consistência, Isolamento e Durabilidade: as garantias de uma transação confiável.", "EASY"},
                    {"Isolamento", "O que evita leituras sujas?", "Um nível de isolamento como READ COMMITTED impede que uma transação veja alterações não confirmadas de outra.", "HARD"},
                    {"Consultas", "Qual a diferença entre INNER JOIN e LEFT JOIN?", "INNER JOIN retorna apenas correspondências; LEFT JOIN mantém todas as linhas da tabela à esquerda.", "MEDIUM"},
                    {"Normalização", "Qual o objetivo da normalização?", "Reduz redundância e anomalias de atualização organizando os dados em tabelas relacionadas.", "MEDIUM"},
                    {"Performance", "Para que serve o EXPLAIN ANALYZE?", "Mostra o plano escolhido pelo otimizador, os tempos reais e permite encontrar gargalos.", "MEDIUM"},
                    {"NoSQL", "Quando um banco de documentos é útil?", "Quando o domínio tem estrutura variável e o acesso por documento é mais natural que joins relacionais.", "HARD"},
                    {"Cache", "Por que um cache precisa de TTL?", "Para limitar dados obsoletos, garantindo que informações antigas sejam eventualmente atualizadas.", "MEDIUM"}
            }),
            entry("Construção de APIs e comunicação entre serviços", new String[][]{
                    {"REST", "O que caracteriza uma API REST?", "Recursos identificados por URI, uso dos verbos HTTP e representações como JSON.", "EASY"},
                    {"HTTP", "Qual método HTTP é idempotente?", "GET, PUT e DELETE produzem o mesmo efeito final mesmo quando repetidos.", "EASY"},
                    {"OpenAPI", "Para que serve uma especificação OpenAPI?", "Descreve endpoints, esquemas e respostas, permitindo documentação e geração de clientes.", "MEDIUM"},
                    {"Versionamento", "Por que versionar uma API?", "Para evoluir contratos sem quebrar clientes que ainda usam a versão anterior.", "MEDIUM"},
                    {"CORS", "O que é CORS?", "É um mecanismo do navegador que controla quais origens podem acessar recursos de outra origem.", "MEDIUM"},
                    {"Paginação", "Qual vantagem da paginação por cursor?", "Evita o custo de OFFSET em tabelas grandes usando o último registro como ponto de referência.", "HARD"},
                    {"Mensageria", "Quando usar filas em vez de chamadas síncronas?", "Quando o produtor não precisa da resposta imediata e deseja desacoplar e absorver picos de carga.", "MEDIUM"},
                    {"Webhook", "O que é um webhook?", "É um callback HTTP enviado por um sistema para notificar outro sobre um evento.", "EASY"},
                    {"Rate limit", "Para que serve o rate limiting?", "Limita o número de requisições por cliente para proteger a API contra abuso e sobrecarga.", "MEDIUM"},
                    {"Contratos", "O que é compatibilidade retroativa?", "É manter o contrato existente funcionando enquanto novas funcionalidades são adicionadas.", "HARD"}
            }),
            entry("Autenticação, autorização e segurança", new String[][]{
                    {"Conceitos", "Qual a diferença entre autenticação e autorização?", "Autenticação confirma quem é o usuário; autorização define o que ele pode fazer.", "EASY"},
                    {"JWT", "O que contém um JWT?", "Cabeçalho, payload e assinatura, codificados em Base64Url e separados por pontos.", "EASY"},
                    {"OAuth2", "Qual o papel do OAuth2?", "Permite que uma aplicação obtenha acesso delegado a recursos sem receber as credenciais do usuário.", "MEDIUM"},
                    {"MFA", "O que é autenticação em dois fatores?", "Exige um segundo elemento além da senha, como código temporário ou chave física.", "EASY"},
                    {"Senhas", "Por que usar salt ao armazenar senhas?", "O salt impede que senhas iguais gerem o mesmo hash e dificulta ataques com tabelas pré-computadas.", "MEDIUM"},
                    {"OWASP", "Como evitar injeção de SQL?", "Usando consultas parametrizadas e validação de entrada, nunca concatenando dados do usuário na SQL.", "MEDIUM"},
                    {"XSS", "O que é XSS?", "É a execução de script malicioso no navegador por conteúdo não sanitizado.", "MEDIUM"},
                    {"CSRF", "Como mitigar CSRF?", "Com tokens anti-CSRF, SameSite cookies e verificação da origem da requisição.", "HARD"},
                    {"RBAC", "O que é RBAC?", "É um modelo de acesso no qual permissões são atribuídas a papéis e usuários recebem esses papéis.", "EASY"},
                    {"Segredos", "Por que não versionar segredos?", "Credenciais no repositório podem ser lidas por qualquer pessoa com acesso ao código e exigem rotação imediata.", "HARD"}
            }),
            entry("Testes automatizados", new String[][]{
                    {"Fundamentos", "O que é um teste unitário?", "Testa uma unidade pequena de código de forma isolada e rápida.", "EASY"},
                    {"JUnit", "Para que serve @BeforeEach no JUnit 5?", "Prepara o cenário antes de cada teste, reduzindo repetição e estado compartilhado.", "EASY"},
                    {"Mockito", "O que faz um mock?", "Substitui uma dependência por um objeto controlado, permitindo verificar chamadas e simular respostas.", "MEDIUM"},
                    {"Pirâmide", "Qual a ideia da pirâmide de testes?", "Ter muitos testes unitários rápidos, menos testes de integração e poucos testes end-to-end.", "MEDIUM"},
                    {"Assertivas", "O que torna uma boa asserção?", "Ela verifica o comportamento observável e falha com uma mensagem que explica o problema.", "EASY"},
                    {"Isolamento", "Por que testes não devem compartilhar estado?", "Estado compartilhado cria dependência entre testes e torna a ordem de execução relevante.", "MEDIUM"},
                    {"Cobertura", "O que mede a cobertura de código?", "Qual proporção de linhas ou ramificações foi executada pelos testes, sem garantir ausência de bugs.", "EASY"},
                    {"Flaky", "O que é um teste instável?", "É um teste que falha intermitentemente sem mudança de código, geralmente por tempo ou ordem.", "HARD"},
                    {"Testcontainers", "Quando usar Testcontainers?", "Quando o teste precisa de dependências reais, como PostgreSQL ou Kafka, em ambiente isolado.", "HARD"},
                    {"TDD", "Qual o ciclo do TDD?", "Escrever um teste que falha, implementar o mínimo para passar e refatorar mantendo os testes verdes.", "MEDIUM"}
            }),
            entry("Arquitetura de software e sistemas distribuídos", new String[][]{
                    {"SOLID", "O que diz o Princípio da Responsabilidade Única?", "Uma classe deve ter apenas um motivo para mudar, concentrando uma responsabilidade.", "EASY"},
                    {"SOLID", "O que propõe o Princípio de Inversão de Dependência?", "Módulos de alto nível devem depender de abstrações, não de implementações concretas.", "MEDIUM"},
                    {"Hexagonal", "Qual a vantagem da arquitetura hexagonal?", "Isola o domínio de frameworks e infraestrutura por meio de portas e adaptadores.", "MEDIUM"},
                    {"CQRS", "O que é CQRS?", "Separa os modelos de escrita e leitura para permitir otimizações independentes.", "HARD"},
                    {"Saga", "Como uma saga mantém consistência?", "Coordena transações locais com ações compensatórias quando uma etapa falha.", "HARD"},
                    {"Resiliência", "O que faz um circuit breaker?", "Interrompe chamadas repetidas a um serviço instável para evitar falha em cascata.", "MEDIUM"},
                    {"CAP", "O que afirma o teorema CAP?", "Em sistemas distribuídos não é possível garantir simultaneamente consistência forte, disponibilidade e tolerância a partições.", "HARD"},
                    {"Service discovery", "Para que serve service discovery?", "Permite que serviços encontrem instâncias disponíveis sem endereços fixos.", "MEDIUM"},
                    {"API gateway", "Qual o papel de um API gateway?", "Centraliza roteamento, autenticação, limitação e observabilidade na entrada dos serviços.", "EASY"},
                    {"ADR", "O que é um ADR?", "Um registro de decisão de arquitetura com contexto, decisão e consequências.", "EASY"}
            }),
            entry("DevOps, nuvem e observabilidade", new String[][]{
                    {"Docker", "Qual a diferença entre imagem e container?", "A imagem é um artefato imutável; o container é uma instância executável dessa imagem.", "EASY"},
                    {"Docker", "Qual a vantagem de um build multi-stage?", "Reduz o tamanho da imagem final separando ferramentas de compilação do runtime.", "MEDIUM"},
                    {"CI/CD", "O que é integração contínua?", "É a prática de integrar e validar mudanças com builds e testes automatizados a cada commit.", "EASY"},
                    {"Kubernetes", "O que é um Pod?", "É a menor unidade executável do Kubernetes, agrupando um ou mais contêineres.", "EASY"},
                    {"Observabilidade", "Quais são os três pilares da observabilidade?", "Logs, métricas e traces, usados para entender o comportamento do sistema.", "MEDIUM"},
                    {"SLO", "O que é um SLO?", "É um objetivo de nível de serviço que define o comportamento esperado para os usuários.", "HARD"},
                    {"IaC", "O que é infraestrutura como código?", "É descrever e provisionar infraestrutura em arquivos versionados, em vez de configurar manualmente.", "MEDIUM"},
                    {"Deploy", "Por que manter deployments reversíveis?", "Para restaurar rapidamente a versão anterior quando uma mudança causa regressão.", "MEDIUM"},
                    {"Health check", "Para que serve um health check?", "Permite que orquestradores e balanceadores verifiquem se a instância está pronta para receber tráfego.", "EASY"},
                    {"Segredos", "Como injetar segredos em um container?", "Por variáveis de ambiente ou volumes de segredos gerenciados, sem embuti-los na imagem.", "HARD"}
            }),
            entry("Java", new String[][]{
                    {"Records", "O que é um record em Java?", "Uma classe imutável cujos componentes geram automaticamente construtor, getters, equals, hashCode e toString.", "EASY"},
                    {"Sealed classes", "Para que servem sealed classes?", "Restringem quais classes podem estender uma hierarquia, permitindo análise exaustiva.", "MEDIUM"},
                    {"Pattern matching", "O que é pattern matching para instanceof?", "É a sintaxe que testa o tipo e já declara a variável tipada na mesma expressão.", "MEDIUM"},
                    {"Virtual threads", "O que são virtual threads?", "Threads leves gerenciadas pela JVM que permitem muitas tarefas bloqueantes com baixo custo.", "HARD"},
                    {"Streams", "Qual a diferença entre map e flatMap?", "map transforma cada elemento em outro; flatMap transforma e achata coleções aninhadas.", "MEDIUM"},
                    {"Optional", "Para que serve Optional?", "Representa explicitamente um valor que pode estar ausente, evitando retornos null.", "EASY"},
                    {"Generics", "O que é type erasure?", "É a remoção de informações de tipo genérico em tempo de execução pelo compilador Java.", "HARD"},
                    {"Lambdas", "O que é uma lambda?", "Uma função anônima que pode ser passada como valor para APIs funcionais.", "EASY"},
                    {"Anotações", "O que faz @Override?", "Garante que o método sobrescreve um método da superclasse ou interface, falhando na compilação se não.", "EASY"},
                    {"JPA", "O que é o estado managed de uma entidade?", "É o estado em que a entidade está associada ao EntityManager e alterações são sincronizadas com o banco.", "MEDIUM"}
            }),
            entry("Spring Boot", new String[][]{
                    {"Auto-configuração", "O que é auto-configuração no Spring Boot?", "É a configuração automática de beans com base nas dependências e propriedades presentes.", "EASY"},
                    {"Starters", "Para que servem os starters?", "Agrupam dependências comuns de um domínio, como web ou data-jpa, em um único artifact.", "EASY"},
                    {"IoC", "O que é injeção de dependências?", "É o mecanismo pelo qual o container fornece as colaborações de um objeto em vez de criá-las internamente.", "MEDIUM"},
                    {"Escopos", "Qual o escopo padrão de um bean Spring?", "Singleton: uma única instância por contexto de aplicação.", "EASY"},
                    {"Profiles", "Para que servem profiles?", "Permitem ativar configurações diferentes por ambiente, como dev, test e prod.", "MEDIUM"},
                    {"Actuator", "O que o Actuator disponibiliza?", "Endpoints de operação como health, info e metrics para monitorar a aplicação.", "MEDIUM"},
                    {"Transações", "O que faz @Transactional?", "Gerencia uma transação em torno do método, com commit no sucesso e rollback em exceção não tratada.", "MEDIUM"},
                    {"Validação", "Como validar um corpo de requisição?", "Com anotações Bean Validation no DTO e @Valid no parâmetro do controller.", "EASY"},
                    {"Scheduling", "Como agendar tarefas no Spring?", "Com @EnableScheduling e @Scheduled, configurando fixedRate, fixedDelay ou cron.", "HARD"},
                    {"SSE", "O que é SSE?", "Server-Sent Events, um fluxo HTTP unidirecional do servidor para o navegador.", "HARD"}
            }),
            entry("Estrutura de Dados", new String[][]{
                    {"Arrays", "Qual a diferença entre array e lista ligada?", "Array tem acesso aleatório O(1); lista ligada insere e remove nós sem realocar, mas acessa em O(n).", "EASY"},
                    {"Pilha", "Qual a ordem de uma pilha?", "LIFO: o último elemento inserido é o primeiro removido.", "EASY"},
                    {"Fila", "Qual a ordem de uma fila?", "FIFO: o primeiro elemento inserido é o primeiro removido.", "EASY"},
                    {"Heap", "Para que serve um heap binário?", "Implementa fila de prioridade, mantendo a raiz como menor ou maior elemento.", "MEDIUM"},
                    {"Hash table", "Como uma tabela hash trata colisões?", "Com encadeamento ou sondagem, mantendo vários valores associados ao mesmo hash.", "MEDIUM"},
                    {"Árvores", "O que caracteriza uma BST?", "Para cada nó, valores menores ficam à esquerda e maiores à direita.", "EASY"},
                    {"Grafos", "Qual a diferença entre BFS e DFS?", "BFS explora por níveis com fila; DFS aprofunda um caminho com pilha ou recursão.", "MEDIUM"},
                    {"Complexidade", "Qual a complexidade da busca binária?", "O(log n) em um array ordenado.", "EASY"},
                    {"Big O", "O que descreve a notação Big O?", "O limite superior assintótico do crescimento do tempo ou espaço com o tamanho da entrada.", "MEDIUM"},
                    {"Árvores balanceadas", "Por que balancear uma árvore?", "Para evitar degenerar em lista e manter operações em O(log n).", "HARD"}
            }),
            entry("Arquitetura", new String[][]{
                    {"Clean architecture", "Qual a regra de dependência da clean architecture?", "As dependências apontam para o domínio, que não conhece frameworks ou infraestrutura.", "MEDIUM"},
                    {"Camadas", "O que pertence à camada de aplicação?", "Casos de uso que orquestram o domínio, sem detalhes de UI ou persistência.", "MEDIUM"},
                    {"DDD", "O que é um domínio rico?", "Um modelo que encapsula regras de negócio e invariantes nas entidades e objetos de valor.", "HARD"},
                    {"Monólito", "Qual a vantagem de um monólito bem modularizado?", "Simplicidade de deploy e depuração com fronteiras internas claras.", "EASY"},
                    {"Microsserviços", "Qual o custo principal de microsserviços?", "Complexidade operacional, contratos de rede e consistência distribuída.", "MEDIUM"},
                    {"Factory", "Qual a intenção do padrão Factory?", "Centralizar a criação de objetos, escondendo a classe concreta do cliente.", "EASY"},
                    {"Strategy", "Como o padrão Strategy ajuda?", "Permite trocar um algoritmo em tempo de execução sem alterar quem o utiliza.", "MEDIUM"},
                    {"Observer", "O que faz o padrão Observer?", "Notifica automaticamente objetos interessados quando um assunto muda de estado.", "EASY"},
                    {"Repository", "Qual a função do padrão Repository?", "Abstrair o acesso a dados com uma interface semelhante a uma coleção em memória.", "MEDIUM"},
                    {"Acoplamento", "Por que reduzir o acoplamento?", "Para permitir mudar um módulo sem exigir alterações em muitos outros.", "EASY"}
            })
    );

    static final Map<String, String[][]> DRILLS = Map.ofEntries(
            entry("Fundamentos de computação, redes e internet", new String[][]{
                    {"Diagnosticar DNS", "Use comandos de terminal para verificar por que um domínio não resolve.", "nslookup exemplo.com\ndig exemplo.com", "1) nslookup exemplo.com\n2) dig exemplo.com A\n3) conferir registro A e TTL", "EASY", "Redes"},
                    {"Inspecionar handshake TLS", "Descreva como validar o certificado de um site pela linha de comando.", "openssl s_client -connect exemplo.com:443", "openssl s_client -connect exemplo.com:443 -servername exemplo.com\nConferir issuer, validade e SAN.", "HARD", "TLS"},
                    {"Fluxo de pull request", "Liste os passos para integrar uma mudança com revisão.", "git checkout -b feature\n# ...", "git checkout -b feature\ngit add . && git commit -m 'feat'\ngit push -u origin feature\nabrir PR, revisar e fazer merge", "EASY", "Git"}
            }),
            entry("Linguagem de programação e estrutura de código", new String[][]{
                    {"Refatorar recursão", "Transforme a soma recursiva em uma versão com laço e caso base explícito.", "int soma(int[] v, int i) { ... }", "int soma(int[] v) {\n  int total = 0;\n  for (int n : v) total += n;\n  return total;\n}", "MEDIUM", "Recursão"},
                    {"Tratar exceção", "Escreva o tratamento de uma exceção de entrada inválida.", "try { ... }", "try { int n = Integer.parseInt(s); }\ncatch (NumberFormatException e) { throw new IllegalArgumentException('entrada invalida'); }", "EASY", "Exceções"},
                    {"Imutabilidade", "Explique como garantir imutabilidade em uma classe simples.", "class Ponto { int x; }", "final class Ponto {\n  private final int x;\n  Ponto(int x) { this.x = x; }\n  int x() { return x; }\n}", "MEDIUM", "Imutabilidade"}
            }),
            entry("Bancos de dados e armazenamento", new String[][]{
                    {"Índice composto", "Crie um índice para consultas por cliente e status.", "SELECT * FROM pedidos WHERE cliente_id = ? AND status = ?;", "CREATE INDEX idx_pedidos_cliente_status ON pedidos(cliente_id, status);", "MEDIUM", "Índices"},
                    {"Join explícito", "Liste pedidos com seus itens em uma única consulta.", "SELECT * FROM pedidos, itens;", "SELECT p.id, i.sku FROM pedidos p\nJOIN itens i ON i.pedido_id = p.id;", "EASY", "Consultas"},
                    {"Chaves", "Modele cliente e pedido com integridade referencial.", "CREATE TABLE pedidos (cliente_id BIGINT);", "CREATE TABLE clientes (id BIGINT PRIMARY KEY);\nCREATE TABLE pedidos (id BIGINT PRIMARY KEY, cliente_id BIGINT REFERENCES clientes(id));", "EASY", "Modelagem"}
            }),
            entry("Construção de APIs e comunicação entre serviços", new String[][]{
                    {"Status correto", "Escolha o status adequado para criação e conflito.", "POST /api/pedidos -> 200?", "201 Created para sucesso; 409 Conflict quando o recurso já existe.", "EASY", "REST"},
                    {"Paginação por cursor", "Implemente uma consulta com cursor por id.", "SELECT * FROM eventos LIMIT 10;", "SELECT * FROM eventos WHERE id > :cursor ORDER BY id LIMIT 10;", "HARD", "Paginação"},
                    {"Contrato OpenAPI", "Escreva um esqueleto OpenAPI para listar tópicos.", "{}", "openapi: 3.0.3\npaths:\n  /api/topics:\n    get:\n      responses:\n        '200': { description: OK }", "MEDIUM", "OpenAPI"}
            }),
            entry("Autenticação, autorização e segurança", new String[][]{
                    {"Hash de senha", "Descreva o fluxo seguro para armazenar uma senha.", "senha = '123456'", "salt aleatório por usuário + hash com BCrypt/Argon2; armazenar apenas hash e salt.", "MEDIUM", "Senhas"},
                    {"Consulta parametrizada", "Reescreva a consulta para evitar SQL injection.", "SELECT * FROM users WHERE name='entrada' (concatenando texto do usuário)", "PreparedStatement ps = conn.prepareStatement('SELECT * FROM users WHERE name=?');\nps.setString(1, entrada);", "EASY", "OWASP"},
                    {"Verificação JWT", "Liste os passos para validar um JWT recebido.", "Authorization: Bearer ...", "1) extrair token\n2) verificar assinatura e algoritmo\n3) validar exp, iss e aud\n4) conferir permissões", "HARD", "JWT"}
            }),
            entry("Testes automatizados", new String[][]{
                    {"Teste unitário", "Escreva um teste JUnit para uma soma.", "// TODO", "assertEquals(5, Calculadora.soma(2, 3));", "EASY", "JUnit"},
                    {"Mock de serviço", "Teste um controller usando um mock do serviço.", "// TODO", "when(service.findAll()).thenReturn(List.of());\nmockMvc.perform(get('/api/items')).andExpect(status().isOk());", "MEDIUM", "Mockito"},
                    {"Teste de integração", "Descreva um teste com banco real e transação revertida.", "// TODO", "@SpringBootTest + @Transactional\nExecutar operação e verificar estado; rollback ao final do teste.", "HARD", "Testcontainers"}
            }),
            entry("Arquitetura de software e sistemas distribuídos", new String[][]{
                    {"Extrair porta", "Crie uma porta para envio de notificações.", "class EmailService { void send() {} }", "interface Notifier { void send(String msg); }\nclass EmailNotifier implements Notifier { ... }", "MEDIUM", "Hexagonal"},
                    {"Circuit breaker", "Descreva a configuração mínima de um circuit breaker.", "// TODO", "timeout=2s; failureRate=50%; wait=10s\nAbrir circuito após falhas e usar fallback.", "HARD", "Resiliência"},
                    {"ADR", "Escreva um ADR curto para escolha de H2 local.", "# ADR", "Contexto: ambiente local sem servidor.\nDecisão: H2 em arquivo.\nConsequências: simplicidade, sem concorrência distribuída.", "EASY", "ADR"}
            }),
            entry("DevOps, nuvem e observabilidade", new String[][]{
                    {"Dockerfile multi-stage", "Crie um Dockerfile com build e runtime separados.", "FROM java:17", "FROM maven:3-eclipse-temurin-17 AS build\nCOPY . /src\nRUN mvn -f /src package -DskipTests\nFROM eclipse-temurin:17-jre\nCOPY --from=build /src/target/app.jar /app.jar", "MEDIUM", "Docker"},
                    {"Health check", "Adicione um health check ao container.", "FROM eclipse-temurin:17-jre", "HEALTHCHECK --interval=30s CMD curl -f http://localhost:8080/actuator/health || exit 1", "EASY", "Health check"},
                    {"Pipeline CI", "Liste as etapas mínimas de um pipeline de CI.", "checkout", "checkout -> install -> lint -> test -> build -> publish artifact", "EASY", "CI/CD"}
            }),
            entry("Java", new String[][]{
                    {"Record + validação", "Transforme um DTO em record com validação no construtor.", "class UsuarioDto { String nome; }", "public record UsuarioDto(String nome) {\n  public UsuarioDto {\n    if (nome == null || nome.isBlank()) throw new IllegalArgumentException('nome');\n  }\n}", "EASY", "Records"},
                    {"Virtual threads", "Execute tarefas bloqueantes com virtual threads.", "new Thread(() -> tarefa()).start();", "try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {\n  executor.submit(() -> tarefa());\n}", "HARD", "Virtual threads"},
                    {"Streams", "Some idades com Stream API.", "int total = 0;", "int total = pessoas.stream()\n  .mapToInt(Pessoa::idade)\n  .sum();", "MEDIUM", "Streams"}
            }),
            entry("Spring Boot", new String[][]{
                    {"Controller REST", "Crie um endpoint que retorna uma lista.", "@RestController", "@GetMapping('/api/itens')\npublic List<Item> listar() { return service.findAll(); }", "EASY", "Web"},
                    {"Transação", "Anote um método que grava duas entidades na mesma transação.", "public void salvar() {}", "@Transactional\npublic void salvar() {\n  repoA.save(a);\n  repoB.save(b);\n}", "MEDIUM", "Transações"},
                    {"Scheduler", "Agende uma tarefa a cada 30 segundos.", "// TODO", "@Scheduled(fixedDelay = 30000)\npublic void sincronizar() { ... }", "HARD", "Scheduling"}
            }),
            entry("Estrutura de Dados", new String[][]{
                    {"Fila de prioridade", "Implemente uma fila de prioridade com PriorityQueue.", "Queue<Integer> q = new LinkedList<>();", "PriorityQueue<Integer> q = new PriorityQueue<>();\nq.add(3); q.add(1);\nq.poll(); // 1", "EASY", "Heap"},
                    {"BFS", "Escreva o esqueleto de BFS em um grafo.", "// TODO", "Queue<Node> fila = new ArrayDeque<>();\nfila.add(inicio);\nwhile (!fila.isEmpty()) { Node n = fila.poll(); ... }", "MEDIUM", "Grafos"},
                    {"HashMap", "Conte a frequência de palavras com HashMap.", "Map<String, Integer> m = new HashMap<>();", "for (String p : palavras)\n  m.merge(p, 1, Integer::sum);", "MEDIUM", "Hash table"}
            }),
            entry("Arquitetura", new String[][]{
                    {"Strategy", "Troque o cálculo de frete por estratégia.", "double frete = pedido.peso() * 2;", "interface Frete { double calcular(Pedido p); }\nclass Expresso implements Frete { ... }", "MEDIUM", "Strategy"},
                    {"Repository", "Crie uma interface de repositório de tópicos.", "List<Topic> listar()", "interface TopicRepository {\n  List<Topic> findAll();\n  Optional<Topic> findById(Long id);\n}", "EASY", "Repository"},
                    {"Anti-corruption layer", "Descreva uma camada de adaptação para um legado.", "legacy.getCliente()", "Cliente mapear(LegadoCliente c) {\n  return new Cliente(c.nome(), c.documento());\n}", "HARD", "DDD"}
            })
    );

    private static final Difficulty[] DIFFICULTIES = {
            Difficulty.EASY, Difficulty.EASY, Difficulty.EASY,
            Difficulty.MEDIUM, Difficulty.MEDIUM, Difficulty.MEDIUM, Difficulty.MEDIUM,
            Difficulty.HARD, Difficulty.HARD, Difficulty.HARD
    };

    private enum Difficulty { EASY, MEDIUM, HARD }

    private final QuestionService questionService;
    private final FlashcardService flashcardService;
    private final ExerciseService exerciseService;
    private final ContentSeedWriter writer;

    public CuratedContentSeedService(QuestionService questionService,
                                     FlashcardService flashcardService,
                                     ExerciseService exerciseService,
                                     ContentSeedWriter writer) {
        this.questionService = questionService;
        this.flashcardService = flashcardService;
        this.exerciseService = exerciseService;
        this.writer = writer;
    }

    static Map<String, String[][]> facts() {
        return FACTS;
    }

    static Map<String, String[][]> drills() {
        return DRILLS;
    }

    @Transactional
    public int seedTopic(Topic topic) {
        if (topic == null || topic.getName() == null || topic.getId() == null) return 0;
        // Etapa M1: nunca semear catalogo macro dentro do topico especifico de um no.
        String curatedKey = MacroTopics.exactMacroName(topic.getName());
        if (curatedKey == null) return 0;
        String[][] facts = FACTS.get(curatedKey);
        String[][] drills = DRILLS.get(curatedKey);
        if (facts == null) return 0;

        Set<String> questionTexts = new HashSet<>();
        List<Question> questions = questionService.findAll(topic.getId(), null);
        if (questions != null) {
            questions.stream().map(Question::getText)
                    .filter(java.util.Objects::nonNull)
                    .forEach(t -> questionTexts.add(t.trim().toLowerCase()));
        }
        Set<String> cardFronts = new HashSet<>();
        List<Flashcard> cards = flashcardService.findAll(topic.getId());
        if (cards != null) {
            cards.stream().map(Flashcard::getFront)
                    .filter(java.util.Objects::nonNull)
                    .forEach(f -> cardFronts.add(f.trim().toLowerCase()));
        }
        Set<String> exerciseTitles = new HashSet<>();
        List<Exercise> exercises = exerciseService.findAll(topic.getId(), null);
        if (exercises != null) {
            exercises.stream().map(Exercise::getTitle)
                    .filter(java.util.Objects::nonNull)
                    .forEach(e -> exerciseTitles.add(e.trim().toLowerCase()));
        }

        int created = 0;
        List<String> answers = Arrays.stream(facts).map(f -> f[2]).toList();
        for (int i = 0; i < facts.length; i++) {
            String[] fact = facts[i];
            String difficulty = DIFFICULTIES[i % DIFFICULTIES.length].name();
            String front = fact[1].trim();
            String back = fact[2].trim();
            List<String> tags = List.of(fact[0], "curado", "seed");

            if (cardFronts.add(front.toLowerCase())
                    && writer.createFlashcard(front, back, difficulty, tags, topic.getId())) {
                created++;
            }
            if (questionTexts.add(front.toLowerCase())) {
                List<String> options = buildOptions(answers, back, i);
                if (writer.createQuestion(front, options, options.indexOf(back), back,
                        fact[0], difficulty, tags, "MULTIPLE_CHOICE", null, topic.getId())) {
                    created++;
                }
            }
        }

        if (drills != null) {
            for (String[] drill : drills) {
                if (exerciseTitles.add(drill[0].trim().toLowerCase())
                        && writer.createExercise(drill[0], drill[1], drill[2], drill[3],
                        drill[4], drill[5], List.of(drill[5], "curado", "seed"), topic.getId())) {
                    created++;
                }
            }
        }
        return created;
    }

    private List<String> buildOptions(List<String> answers, String correct, int seed) {
        List<String> options = new ArrayList<>();
        options.add(correct);
        for (int offset = 1; options.size() < 4 && offset <= answers.size(); offset++) {
            String candidate = answers.get((seed + offset) % answers.size());
            if (!candidate.equals(correct) && !options.contains(candidate)) options.add(candidate);
        }
        int correctIndex = seed % 4;
        List<String> rotated = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            rotated.add(options.get((i + correctIndex) % options.size()));
        }
        return List.copyOf(rotated);
    }
}
