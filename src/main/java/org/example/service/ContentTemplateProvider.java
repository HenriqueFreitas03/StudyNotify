package org.example.service;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Fonte de conteudo usada pelo enriquecimento CCS.
 *
 * <p>A Fase C do plano fornece textos curados por topico para as secoes do
 * Content Completion Standard. Quando o topico nao possui curadoria, um texto
 * generico e usado como fallback, garantindo que a estrutura CCS seja mantida.</p>
 */
@Component
public class ContentTemplateProvider {

    private static final String VISAO_GERAL = "Visao geral";
    private static final String CONCEITOS_CHAVE = "Conceitos-chave";
    private static final String FUNCIONAMENTO_INTERNO = "Funcionamento interno";
    private static final String EXEMPLO_PRATICO = "Exemplo pratico";
    private static final String BOAS_PRATICAS = "Boas praticas";
    private static final String ERROS_COMUNS = "Erros comuns";
    private static final String PONTOS_CHAVE = "Pontos-chave de revisao";
    private static final String REFERENCIAS = "Referencias";

    private static final Map<String, String> GENERIC = Map.of(
            VISAO_GERAL, "Visao geral do tema %s: conceitos fundamentais, motivacao e onde aplicar no dia a dia.",
            CONCEITOS_CHAVE, "Principais conceitos, definicoes e terminologia essencial de %s.",
            FUNCIONAMENTO_INTERNO, "Como %s funciona internamente: fluxos, estruturas e mecanismos relevantes.",
            EXEMPLO_PRATICO, "Exemplo pratico minimo de %s (codigo, SQL ou configuracao) para consolidar o aprendizado.",
            BOAS_PRATICAS, "Boas praticas recomendadas ao trabalhar com %s em projetos reais.",
            ERROS_COMUNS, "Erros comuns e trade-offs ao usar %s; como evita-los.",
            PONTOS_CHAVE, "Checklist de revisao para %s: o que voce deve saber de cor.",
            REFERENCIAS, "Referencias oficiais e materiais de aprofundamento sobre %s."
    );

    private static final Map<String, Map<String, String>> CURATED = Map.ofEntries(
            Map.entry("Fundamentos de computação, redes e internet", sections(
                    "Computacao, redes e internet cobrem desde CPU, memoria e processos ate como pacotes viajam entre sistemas. Entender as camadas ajuda a diagnosticar lentidao, falhas de DNS, certificados e conectividade.",
                    "- CPU, memoria, processos e threads.\n- Modelo OSI/TCP-IP, IP, TCP e UDP.\n- DNS, DHCP, NAT, proxy e firewall.\n- HTTP/HTTPS, TLS e certificados.\n- Terminal e Git no fluxo de desenvolvimento.",
                    "Uma requisicao web passa por DNS (nome para IP), roteamento IP, TCP (handshake e controle de fluxo) e TLS (cifra e autentica). O servidor devolve status, headers e corpo; caches e proxies reduzem latencia.",
                    "```bash\nnslookup exemplo.com\ndig exemplo.com A\ncurl -I https://exemplo.com\nopenssl s_client -connect exemplo.com:443 -servername exemplo.com\n```",
                    "Diagnostique de baixo para cima (DNS, conectividade, TLS, HTTP). Use HTTPS, mantenha certificados validos, prefira comandos simples (curl, dig, ps) e trabalhe com PRs pequenos.",
                    "Confundir TCP com UDP, esquecer o TTL ao investigar cache de DNS, ignorar certificados expirados, rodar comandos destrutivos sem revisar e commitar segredos no Git.",
                    "- Explicar resolucao DNS e TTL.\n- Diferenciar TCP e UDP.\n- Descrever o handshake TLS.\n- Configurar proxy reverso basico.\n- Executar comandos essenciais de terminal.\n- Aplicar o fluxo branch/commit/PR.",
                    "MDN Web Docs, Cloudflare Learning, Pro Git e GitHub Docs."
            )),
            Map.entry("Linguagem de programação e estrutura de código", sections(
                    "Estrutura de codigo trata de como organizar tipos, funcoes e modulos para que o software seja legivel, testavel e evolutivo. A base inclui logica, OOP, programacao funcional, tratamento de erros e principios de design.",
                    "- Tipos, variaveis e controle de fluxo.\n- Funcoes, imutabilidade e efeitos colaterais.\n- OOP: encapsulamento, heranca e polimorfismo.\n- Excecoes e tratamento de erros.\n- SOLID, Clean Code e design patterns.",
                    "O codigo e traduzido em instrucoes executaveis (compilacao/interpretacao) e usa pilha de chamadas, heap e colecoes. A organizacao em modulos define acoplamento e coesao, impactando testes e manutencao.",
                    "```java\nfinal class Ponto {\n    private final int x;\n    private final int y;\n\n    Ponto(int x, int y) {\n        this.x = x;\n        this.y = y;\n    }\n}\n```",
                    "Prefira funcoes pequenas e nomes claros, composicao sobre heranca, imutabilidade quando possivel, tratamento explicito de erros e testes automatizados. Refatore continuamente e revise codigo em pares.",
                    "Classes gigantes, heranca profunda, estado global mutavel, excecoes engolidas e logica duplicada. Evite otimizar antes de medir e nao esconda regras de negocio em controllers.",
                    "- Aplicar SRP, OCP e DIP.\n- Diferenciar checked e unchecked exceptions.\n- Reconhecer code smells.\n- Escrever funcoes puras.\n- Testar comportamento, nao implementacao.",
                    "Refactoring Guru, Clean Code, Effective Java e documentacao oficial da linguagem."
            )),
            Map.entry("Bancos de dados e armazenamento", sections(
                    "Bancos de dados organizam dados para consulta e escrita confiaveis. O estudo cobre modelagem relacional, SQL, indices, transacoes, cache e quando usar NoSQL.",
                    "- Modelagem, chaves e normalizacao.\n- JOINs, agregacoes e window functions.\n- Indices e planos de execucao.\n- Transacoes ACID e isolamento.\n- Cache, replicacao e sharding.",
                    "O banco interpreta a consulta, o otimizador escolhe indices e o executor le paginas do disco/cache. Transacoes mantem atomicidade e isolamento; indices aceleram leitura ao custo de espaco e escrita.",
                    "```sql\nCREATE INDEX idx_pedidos_cliente_status ON pedidos(cliente_id, status);\n\nEXPLAIN ANALYZE\nSELECT id, status\nFROM pedidos\nWHERE cliente_id = 42 AND status = 'ABERTO';\n```",
                    "Modele pelas consultas reais, crie indices compostos respeitando o prefixo mais a esquerda, mantenha transacoes curtas, use consultas parametrizadas e monitore slow queries.",
                    "N+1 queries, indices sem uso, SELECT *, transacoes longas com locks, concatenacao de SQL e cache sem TTL/invalidacao. Desnormalizar sem medir custo gera anomalias.",
                    "- Diferenciar INNER e LEFT JOIN.\n- Explicar ACID.\n- Ler um EXPLAIN.\n- Escolher indices por query.\n- Reconhecer quando NoSQL e cache fazem sentido.",
                    "PostgreSQL Docs, Use The Index Luke, Baeldung, MongoDB Manual e Redis Docs."
            )),
            Map.entry("Construção de APIs e comunicação entre serviços", sections(
                    "APIs definem contratos entre sistemas. O estudo cobre REST, GraphQL, gRPC, WebSockets, documentacao, mensageria e integracao resiliente.",
                    "- Recursos, verbos HTTP e status codes.\n- Idempotencia e versionamento.\n- Contratos OpenAPI.\n- Comunicacao sincrona e assincrona.\n- Mensageria, webhooks e rate limiting.",
                    "O cliente envia uma requisicao HTTP, o servidor roteia para um handler, valida o contrato, executa a regra e devolve status/representacao. Em mensageria, produtores publicam eventos e consumidores processam com retry e idempotencia.",
                    "```http\nPOST /api/pedidos HTTP/1.1\nContent-Type: application/json\n\n{\"clienteId\": 42}\n\nHTTP/1.1 201 Created\nLocation: /api/pedidos/123\n```",
                    "Versionar contratos, usar status codes corretos, paginar listas, validar entrada, aplicar timeouts/retries e documentar com OpenAPI. Prefira idempotencia em operacoes repetiveis.",
                    "Retornar 200 para tudo, quebrar contrato sem versionar, expor entidades internas, ignorar paginacao e nao tratar duplicidade de eventos. Evite chamadas chatty entre servicos.",
                    "- Escolher status codes adequados.\n- Explicar idempotencia.\n- Paginar por cursor.\n- Desenhar um contrato OpenAPI.\n- Decidir entre fila e chamada sincrona.",
                    "OpenAPI Spec, MDN HTTP, Kafka Docs, RabbitMQ Docs e Spring MVC."
            )),
            Map.entry("Autenticação, autorização e segurança", sections(
                    "Seguranca de aplicacoes garante que apenas identidades e permissoes corretas acessem recursos. O estudo cobre autenticacao, autorizacao, OWASP, tokens e gestao de segredos.",
                    "- Autenticacao vs autorizacao.\n- Senhas com bcrypt/argon2 e salt.\n- JWT, OAuth2 e OIDC.\n- RBAC/ABAC e least privilege.\n- OWASP Top 10, CORS e rate limiting.",
                    "Na autenticacao, credenciais sao verificadas e um token/sessao e emitido. Na autorizacao, cada requisicao e comparada com permissoes. JWT e validado por assinatura, expiracao e claims antes de liberar o recurso.",
                    "```text\nAuthorization: Bearer <jwt>\n\n1) verificar assinatura e algoritmo\n2) validar exp, iss e aud\n3) conferir roles/scopes\n4) negar por padrao (least privilege)\n```",
                    "Use hashing forte para senhas, HTTPS em transito, consultas parametrizadas, CSP e cookies SameSite. Guarde segredos em vault/env, rotacione credenciais e aplique menor privilegio.",
                    "Concatenar SQL, confiar em validacao apenas no cliente, logar tokens/senhas, usar JWT sem expiracao e liberar CORS para qualquer origem. Segredos no repositorio exigem rotacao imediata.",
                    "- Diferenciar autenticacao e autorizacao.\n- Explicar claims de um JWT.\n- Mitigar SQL injection e XSS.\n- Escolher fluxo OAuth2.\n- Aplicar least privilege.",
                    "OWASP Top Ten, JWT.io, OAuth 2.0 RFC e Spring Security Docs."
            )),
            Map.entry("Testes automatizados", sections(
                    "Testes automatizados protegem a evolucao do software com feedback rapido. O estudo cobre piramide de testes, JUnit, Mockito, integracao e boas praticas de qualidade.",
                    "- Piramide: unitarios, integracao e E2E.\n- JUnit 5 e Mockito.\n- Testes de contrato e Testcontainers.\n- TDD e BDD.\n- Cobertura, determinismo e flaky tests.",
                    "Um teste prepara o cenario, executa a unidade sob teste e verifica o comportamento observavel. Mocks isolam dependencias; testes de integracao sobem componentes reais; E2E percorrem o fluxo do usuario.",
                    "```java\n@Test\nvoid somaDoisNumeros() {\n    assertEquals(5, Calculadora.soma(2, 3));\n}\n```",
                    "Teste comportamento e casos de borda, mantenha testes rapidos e independentes, isole dados, evite sleeps e rode a suite no CI a cada mudanca.",
                    "Testes acoplados a implementacao, estado compartilhado, dependencia de ordem, cobertura como meta unica e flaky tests por timing. Nao mocke o que voce deveria testar de verdade.",
                    "- Explicar a piramide de testes.\n- Escrever teste com JUnit/Mockito.\n- Diferenciar mock, stub e fake.\n- Reconhecer flaky tests.\n- Aplicar red-green-refactor.",
                    "JUnit 5 User Guide, Mockito Docs, Testcontainers e Martin Fowler."
            )),
            Map.entry("Arquitetura de software e sistemas distribuídos", sections(
                    "Arquitetura define componentes, fronteiras e comunicacao para atender requisitos funcionais e nao funcionais. Sistemas distribuidos adicionam latencia, falhas parciais e consistencia eventual.",
                    "- Clean/Hexagonal e separacao de camadas.\n- DDD, bounded contexts e agregados.\n- Microsservicos e database per service.\n- Sagas, CQRS e event sourcing.\n- CAP, resiliencia e observabilidade.",
                    "Servicos se comunicam por rede e podem falhar de forma independente. Resiliencia usa timeout, retry com backoff, circuit breaker e idempotencia; consistencia entre servicos e obtida por sagas ou eventos.",
                    "```text\nCliente -> API Gateway -> Servico de Pedidos\n                          -> topico pedido.criado\n                          -> Servico de Pagamento (idempotente)\n```",
                    "Defina fronteiras por dominio, prefira contratos versionados, aplique menor privilegio entre servicos, observe logs/metricas/traces e mantenha deploys pequenos e reversiveis.",
                    "Microsservicos sem observabilidade, contratos quebrados, chamadas chatty, banco compartilhado entre servicos e sagas sem compensacao. Evite distribuicao prematura de um monolito simples.",
                    "- Aplicar regra de dependencia.\n- Diferenciar monolito modular e microsservicos.\n- Explicar saga e CQRS.\n- Escolher entre consistencia forte e eventual.\n- Desenhar circuit breaker.",
                    "Microservices.io, Martin Fowler, System Design Primer, Refactoring Guru."
            )),
            Map.entry("DevOps, nuvem e observabilidade", sections(
                    "DevOps integra desenvolvimento e operacao para entregar software com frequencia e seguranca. O estudo cobre containers, Kubernetes, CI/CD, cloud e observabilidade.",
                    "- Docker: imagem, container e registry.\n- Kubernetes: pods, services e deployments.\n- CI/CD com GitHub Actions.\n- Infra as Code e cloud.\n- Logs, metricas, traces e SLIs/SLOs.",
                    "O pipeline compila, testa e publica um artefato imutavel. O orquestrador agenda containers e faz health checks; telemetria alimenta dashboards e alertas, permitindo resposta rapida a incidentes.",
                    "```yaml\nname: ci\non: [push]\njobs:\n  build:\n    runs-on: ubuntu-latest\n    steps:\n      - uses: actions/checkout@v4\n      - run: mvn -B test\n```",
                    "Automatize build/test/deploy, use imagens pequenas e multi-stage, configure liveness/readiness, gerencie segredos fora da imagem e mantenha rollback simples.",
                    "Deploy manual sem rollback, imagens gigantes, segredos na imagem, falta de health check e alertas sem acao. Nao confunda metricas com observabilidade completa.",
                    "- Diferenciar imagem e container.\n- Explicar pod e service.\n- Descrever pipeline CI/CD.\n- Diferenciar liveness e readiness.\n- Relacionar logs, metricas e traces.",
                    "Docker Docs, Kubernetes Docs, GitHub Actions Docs e OpenTelemetry."
            )),
            Map.entry("Java", sections(
                    "Java e uma linguagem orientada a objetos, fortemente tipada, compilada para bytecode e executada na JVM. O foco do estudo inclui modelagem de dominio, APIs modernas, concorrencia e o ecossistema Spring.",
                    "- JVM, JRE e JDK.\n- Tipos, generics e colecoes.\n- Excecoes checked/unchecked.\n- Streams, Optional, records e sealed classes.\n- Virtual threads e concorrencia.",
                    "O codigo-fonte vira bytecode; a JVM interpreta e compila em tempo de execucao, gerencia heap/stack e coleta de lixo. Cada thread tem stack propria e as virtual threads sao escalonadas pela JVM sobre carrier threads.",
                    "```java\npublic record Usuario(String nome) {\n    public Usuario {\n        if (nome == null || nome.isBlank()) {\n            throw new IllegalArgumentException(\"nome obrigatorio\");\n        }\n    }\n}\n```",
                    "Prefira imutabilidade e composicao, use injecao de dependencia, trate excecoes explicitamente, escreva testes com JUnit/Mockito e meca antes de otimizar concorrencia.",
                    "NullPointerException por falta de validacao, heranca profunda, vazamentos por caches sem eviction, data races e uso indevido de synchronized com virtual threads (pinning).",
                    "- Explicar JVM/JDK/JRE.\n- Diferenciar checked e unchecked.\n- Usar records e sealed classes.\n- Escrever streams.\n- Identificar problemas de concorrencia.",
                    "Oracle Java Docs, Dev.java, JEPs e Effective Java."
            )),
            Map.entry("Spring Boot", sections(
                    "Spring Boot simplifica a criacao de aplicacoes Spring com auto-configuracao, starters e servidor embutido. O estudo cobre web, persistencia, seguranca, configuracao e testes.",
                    "- @SpringBootApplication e component scan.\n- Injecao de dependencia e escopos.\n- Spring MVC e validacao.\n- Spring Data JPA e transacoes.\n- Spring Security, Actuator e profiles.",
                    "O contexto Spring cria e injeta beans conforme o classpath e as propriedades. O DispatcherServlet roteia requisicoes para controllers; transacoes delimitam a persistencia e o Actuator expoe saude e metricas.",
                    "```java\n@RestController\n@RequestMapping(\"/api/itens\")\npublic class ItemController {\n    private final ItemService service;\n\n    public ItemController(ItemService service) {\n        this.service = service;\n    }\n\n    @GetMapping\n    public List<Item> listar() {\n        return service.findAll();\n    }\n}\n```",
                    "Controllers finos, logica em services, DTOs na API, transacoes curtas, validacao com Bean Validation, tratamento global de erros e configuracao externalizada por profiles.",
                    "N+1 queries por lazy loading, expor entidades JPA, transacoes longas, esquecer @Valid e usar @Autowired em campos. Perfis mal configurados podem apontar para o banco errado.",
                    "- Explicar auto-configuracao.\n- Injetar dependencia por construtor.\n- Mapear endpoints REST.\n- Delimitar transacoes.\n- Configurar profiles e Actuator.",
                    "Spring Boot Reference, Spring Framework, Spring Data JPA e Spring Security."
            )),
            Map.entry("Estrutura de Dados", sections(
                    "Estruturas de dados organizam informacao para operacoes eficientes. A escolha impacta complexidade de tempo e espaco, escalabilidade e legibilidade do codigo.",
                    "- Arrays, listas ligadas, pilhas e filas.\n- Hash tables, arvores e heaps.\n- Grafos e algoritmos de busca.\n- Big-O e analise amortizada.\n- Estruturas avancadas (Trie, Union-Find).",
                    "Arrays oferecem acesso O(1); listas ligadas inserem/removem em O(1) nos extremos; hash tables tem O(1) medio; arvores balanceadas e heaps operam em O(log n). Grafos sao explorados por BFS (fila) ou DFS (pilha/recursao).",
                    "```java\nMap<String, Integer> frequencia = new HashMap<>();\nfor (String palavra : palavras) {\n    frequencia.merge(palavra, 1, Integer::sum);\n}\n```",
                    "Escolha a estrutura pelo padrao de acesso, meca antes de otimizar, considere memoria e pior caso, e prefira as colecoes da biblioteca padrao antes de implementar a sua.",
                    "Usar lista para busca frequente, ignorar pior caso de hash, esquecer de balancear arvores, BFS com pilha e complexidade calculada de forma incorreta.",
                    "- Comparar array e lista ligada.\n- Explicar complexidade de HashMap.\n- Diferenciar BFS e DFS.\n- Reconhecer quando usar heap.\n- Calcular Big-O.",
                    "CLRS, LeetCode, NeetCode e Exercism."
            )),
            Map.entry("Arquitetura", sections(
                    "Arquitetura organiza o software em fronteiras claras para reduzir acoplamento e facilitar evolucao. O estudo cobre principios, camadas, DDD, padroes e resiliencia.",
                    "- SOLID e separacao de responsabilidades.\n- Camadas, Clean e Hexagonal.\n- DDD: entidades, agregados e contexts.\n- Padroes Factory, Strategy, Observer e Repository.\n- ADR e diagramas C4.",
                    "Dependencias apontam para o dominio; adaptadores isolam frameworks e I/O. Casos de uso orquestram regras de negocio, enquanto repositorios abstraem persistencia e permitem testes sem infraestrutura.",
                    "```java\ninterface Frete {\n    double calcular(Pedido pedido);\n}\n\nclass FreteExpresso implements Frete {\n    public double calcular(Pedido pedido) {\n        return pedido.peso() * 2.5;\n    }\n}\n```",
                    "Mantenha o dominio independente de frameworks, documente decisoes com ADR, prefira modularidade e testes, e evolua a arquitetura de forma incremental. Evite over-engineering.",
                    "God classes, acoplamento a frameworks no dominio, camadas vazias por formalismo, heranca no lugar de composicao e arquitetura definida sem requisitos nao funcionais.",
                    "- Aplicar SOLID.\n- Explicar regra de dependencia.\n- Diferenciar camadas e hexagonal.\n- Escolher um design pattern.\n- Registrar uma decisao com ADR.",
                    "Refactoring Guru, Martin Fowler, Clean Architecture e Microservices.io."
            ))
    );

    private static final Map<String, Map<String, String>> CURATED_BY_KEY = index(CURATED);

    public String sectionText(String topicName, String section) {
        String display = (topicName == null || topicName.isBlank()) ? "o tema" : topicName.trim();
        Map<String, String> curated = curatedFor(display);
        if (curated != null) {
            String text = curated.get(section);
            if (text != null && !text.isBlank()) {
                return text;
            }
        }
        String template = GENERIC.getOrDefault(section, "Conteudo sobre %s.");
        return String.format(template, display);
    }

    public boolean hasCuratedContent(String topicName) {
        return curatedFor(topicName) != null;
    }

    /** Acesso estatico ao catalogo curado, usado pelo preenchimento de nos (Etapa L1). */
    public static boolean isCuratedTopic(String topicName) {
        return curatedFor(topicName) != null;
    }

    /**
     * Identifica se o corpo de uma secao CCS foi produzido pelo fallback generico
     * (template com {@code %s}), em vez de conteudo curado ou escrito pelo usuario.
     * A comparacao ignora acentos, caixa e espacos.
     */
    public static boolean isGenericSectionText(String section, String text) {
        if (section == null || text == null) return false;
        String normalized = collapse(text);
        String template = GENERIC.get(section);
        if (template == null) template = "Conteudo sobre %s.";
        String pattern = "^" + Pattern.quote(collapse(template)).replace("%s", "\\E.*\\Q") + "$";
        return Pattern.compile(pattern, Pattern.DOTALL).matcher(normalized).matches();
    }

    /**
     * Verdadeiro quando ao menos uma secao CCS do resumo esta preenchida apenas
     * com o fallback generico (ou o texto do resumo e vazio/marcador sem conteudo).
     */
    public static boolean hasGenericCcsSections(String content) {
        if (content == null || content.isBlank()) return true;
        Map<String, String> bodies = new LinkedHashMap<>();
        String current = null;
        StringBuilder body = new StringBuilder();
        for (String line : content.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("## ")) {
                if (current != null) bodies.put(current, body.toString().trim());
                current = trimmed.substring(3).trim();
                body.setLength(0);
            } else if (current != null) {
                body.append(line).append('\n');
            }
        }
        if (current != null) bodies.put(current, body.toString().trim());
        if (bodies.isEmpty()) return true;
        for (Map.Entry<String, String> entry : bodies.entrySet()) {
            String section = matchSection(entry.getKey());
            if (section == null || entry.getValue().isBlank()
                    || isGenericSectionText(section, entry.getValue())) {
                return true;
            }
        }
        return false;
    }

    private static String matchSection(String header) {
        String normalized = normalizeKey(header);
        for (String section : ContentCoverageService.CCS_SECTIONS) {
            String target = normalizeKey(section);
            if (normalized.equals(target) || normalized.startsWith(target + " ")
                    || normalized.startsWith(target + ":")
                    || normalized.startsWith(target + "/")
                    || normalized.startsWith(target + " -")) {
                return section;
            }
        }
        return null;
    }

    private static String collapse(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .replaceAll("(?s)<!--.*?-->", "")
                .replaceAll("\\s+", " ");
        return decomposed;
    }

    private static Map<String, String> curatedFor(String topicName) {
        if (topicName == null || topicName.isBlank()) return null;
        // Etapa M1: sem alias — apenas os 12 topicos macro exatos tem curadoria CCS.
        return CURATED_BY_KEY.get(normalizeKey(topicName));
    }

    /**
     * Verdadeiro quando o corpo de uma secao CCS foi copiado do catalogo curado
     * de algum macro-topico (ex.: resumo do no "Testes automatizados" que
     * compartilha o Topic com o macro).
     */
    public static boolean isMacroCuratedSection(String section, String body) {
        if (section == null || body == null) return false;
        String normalized = collapse(body);
        for (Map<String, String> curated : CURATED.values()) {
            String macroBody = curated.get(section);
            if (macroBody != null && collapse(macroBody).equals(normalized)) return true;
        }
        return false;
    }

    public List<String> sections() {
        return ContentCoverageService.CCS_SECTIONS;
    }

    private static Map<String, String> sections(String visaoGeral,
                                                String conceitosChave,
                                                String funcionamentoInterno,
                                                String exemploPratico,
                                                String boasPraticas,
                                                String errosComuns,
                                                String pontosChave,
                                                String referencias) {
        return Map.of(
                VISAO_GERAL, visaoGeral,
                CONCEITOS_CHAVE, conceitosChave,
                FUNCIONAMENTO_INTERNO, funcionamentoInterno,
                EXEMPLO_PRATICO, exemploPratico,
                BOAS_PRATICAS, boasPraticas,
                ERROS_COMUNS, errosComuns,
                PONTOS_CHAVE, pontosChave,
                REFERENCIAS, referencias
        );
    }

    private static Map<String, Map<String, String>> index(Map<String, Map<String, String>> source) {
        Map<String, Map<String, String>> indexed = new HashMap<>();
        source.forEach((key, value) -> indexed.put(normalizeKey(key), value));
        return Map.copyOf(indexed);
    }

    static String normalizeKey(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
    }
}
