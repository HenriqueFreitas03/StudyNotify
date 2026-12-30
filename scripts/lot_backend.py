"""Catalogo do lote backend (10 nos TOPIC, Etapa M2)."""

from node_catalog_lib import NodePack, e, f, q

PACKS = [
    NodePack(
        roadmap_slug="backend",
        title="HTTP, DNS e redes",
        docs_url="https://developer.mozilla.org/en-US/docs/Web/HTTP",
        overview=(
            "No ciclo de uma requisicao web do backend, o cliente primeiro resolve o nome do host via DNS, "
            "estabelece uma conexao TCP (ou QUIC em HTTP/3), negocia TLS e so depois envia a linha de "
            "requisicao, cabecalhos e corpo HTTP. Cada camada adiciona sua propia cabecalho e pode falhar "
            "isoladamente: NXDOMAIN, connection refused, handshake TLS invalido, 408, 429 ou 502. "
            "Dominar essa cadeia permite classificar incidentes por camada em vez de tentar correcoes as cegas."
        ),
        concepts=(
            ("Resolucao DNS recursiva", "O resolvedor consulta raiz, TLD e autoritativa, respeitando TTL; cached entries podem mascarar mudancas recentes."),
            ("TCP e handshake", "SYN, SYN-ACK, ACK establish a conexao com controle de fluxo e retransmissao; UDP nao garante entrega."),
            ("Cifra e autenticacao TLS 1.3", "Autentica o servidor por certificado assinado por CA, negocia chaves efimeras e cifra o canal HTTP."),
            ("Metodos e semantica", "GET e HEAD sao seguros e cacheaveis; PUT e DELETE devem ser idempotentes; POST cria ou dispara acao."),
            ("Status HTTP", "2xx confirma sucesso, 3xx indica redirecionamento, 4xx fault do cliente e 5xx fault do servidor ou gateway."),
            ("Cabecalhos de cache", "Cache-Control, ETag, Last-Modified e Vary definem revalidacao e evitam servir resposta errada a outro usuario."),
        ),
        mechanism=(
            "Ao receber https://api.exemplo.com/v1/pedidos, o sistema operacional consulta /etc/hosts e o "
            "resolver DNS, obtendo um endereco IP. O cliente abre socket TCP na porta 443, executa o handshake "
            "TLS verificando cadeia de certificados, hostname e validade, e envia a requisicao HTTP/1.1 ou "
            "HTTP/2 com Host, Accept, Authorization e body. Proxy reverso e load balancer podem terminar TLS "
            "e repassar X-Forwarded-For. O backend processa, devolve status, headers e payload; Connection: "
            "keep-alive reutiliza o socket. Timeouts de conexao e de leitura evitam threads presas em peers lentos."
        ),
        example=(
            "```bash\n"
            "dig +short api.exemplo.com A\n"
            "curl -v --max-time 5 -H 'Accept: application/json' https://api.exemplo.com/v1/pedidos\n"
            "openssl s_client -connect api.exemplo.com:443 -servername api.exemplo.com </dev/null\n"
            "```\n\n"
            "O `dig` isola a camada DNS e mostra o TTL; `curl -v` exibe DNS, TCP, TLS e cabecalhos trocados "
            "com o servidor; `openssl s_client` confirma qual certificado foi apresentado na negociacao. "
            "Rodar os tres comandos em sequencia localiza a camada exata de uma falha de conectividade."
        ),
        practices=(
            "Defina timeouts de conexao e leitura em todo cliente HTTP e propague o prazo entre servicos.",
            "Use HTTPS em todas as rotas internas e externas, com certificados renovados automaticamente.",
            "Prefira idempotencia em PUT/DELETE e inclua Idempotency-Key em POST de efeitos criticos.",
            "Configure Cache-Control e ETag por recurso, separando dados publicos de respostas autenticadas.",
            "Registre status, latencia e tamanho da resposta com correlacao por request id no gateway.",
        ),
        pitfalls=(
            "Culpar o servidor por erro 502 quando a causa real e DNS expirado ou upstream sem health check.",
            "Confiar em IP fixo de balanceador sem considerar TTL de DNS e failover multi-regiao.",
            "Ignorar Vary: Authorization e vazar resposta cacheada de um usuario para outro.",
            "Usar POST para consultas cacheaveis, perdendo reuso de CDN e ficando vulneravel a duplicidade.",
            "Deixar conexoes keep-alive sem limite de tempo ocioso e esgotar o pool de sockets.",
        ),
        review=(
            "Desenhar a sequencia DNS -> TCP -> TLS -> HTTP e apontar onde cada status pode nascer.",
            "Distinguir metodos seguros, idempotentes e nao idempotentes com exemplos de endpoints reais.",
            "Explicar como Cache-Control, ETag e Vary interagem em respostas autenticadas.",
            "Interpretar a saida de curl -v e dig para diagnosticar uma falha de producao.",
            "Listar timeouts e retries seguros para uma chamada entre dois servicos internos.",
        ),
        references=(
            "MDN HTTP Overview: metodos, status codes, cabecalhos e arquitetura de mensagens.",
            "RFC 9110 (HTTP Semantics): definicao normativa de idempotencia, cache e condicoes.",
            "Cloudflare Learning DNS: resolucao recursiva, tipos de registro e TTL.",
            "RFC 8446 (TLS 1.3): handshake, autenticacao de servidor e segredo compartilhado.",
        ),
        questions=(
            q("Em uma chamada HTTPS que falha com NXDOMAIN, qual camada deve ser investigada primeiro?",
              "Resolucao DNS do nome do host, pois o endereco IP nao foi obtido",
              "Handshake TLS, pois o certificado foi rejeitado",
              "Corpo da resposta HTTP, pois o JSON veio malformado",
              "Pool de conexoes do banco de dados do backend",
              "NXDOMAIN e retornado pelo DNS quando o nome nao possui registro, antes de existir socket TCP ou requisicao HTTP."),
            q("Qual combinacao de metodos HTTP e correta quanto a seguranca e idempotencia?",
              "GET e seguro; PUT e DELETE sao idempotentes",
              "GET e idempotente; POST tambem e seguro",
              "POST e seguro; PATCH e sempre idempotente",
              "DELETE e seguro; HEAD modifica estado",
              "GET/HEAD nao alteram recurso; PUT e DELETE produzem o mesmo estado final quando repetidos, ao contrario de POST."),
            q("O que o cabecalho Vary: Authorization evita em uma resposta cacheada?",
              "Que um cache sirva a resposta de um usuario autenticado a outro com credenciais diferentes",
              "Que o servidor rejeite requisicoes sem certificado TLS",
              "Que o DNS devolva registros A e AAAA em ordem diferente",
              "Que o TCP retransmita segmentos fora de ordem",
              "Vary faz o cache considerar o cabecalho Authorization como parte da chave de variacao da representacao."),
            q("Qual e a ordem correta dos eventos em uma requisicao HTTPS nova?",
              "DNS -> TCP -> TLS -> requisicao HTTP",
              "TLS -> DNS -> HTTP -> TCP",
              "HTTP -> TLS -> DNS -> TCP",
              "TCP -> HTTP -> DNS -> TLS",
              "O cliente resolve o nome, abre o socket TCP, negocia TLS e somente depois escreve a requisicao HTTP."),
            q("Um gateway devolve 502 Bad Gateway. O que essa resposta indica com mais precisao?",
              "O gateway recebeu resposta invalida ou falhou ao contatar o upstream",
              "O cliente enviou sintaxe HTTP invalida",
              "O recurso foi movido permanentemente para outra URL",
              "O cliente nao apresentou token de autenticacao",
              "5xx indica falha no lado do servidor; 502 especificamente aponta problema entre proxy/gateway e o servico de origem."),
            q("Qual pratica reduz o risco de duplicar um pedido quando um cliente HTTP reenvia POST apos timeout?",
              "Enviar uma chave Idempotency-Key e registrar o resultado da primeira requisicao",
              "Trocar o metodo para GET mantendo o mesmo corpo JSON",
              "Desativar keep-alive e abrir uma nova conexao TCP a cada tentativa",
              "Aumentar o TTL do registro DNS do dominio",
              "A chave de idempotencia permite ao servidor reconhecer a repeticao e devolver a resposta original sem reprocessar."),
            q("Por que TTL baixo em registros DNS de um load balancer facilita failover?",
              "Porque resolvedores e clientes voltam a consultar o nome mais cedo e obtem o novo IP",
              "Porque o handshake TLS e renegociado com mais rapidez",
              "Porque o HTTP/2 multiplexa mais streams na mesma conexao",
              "Porque o certificado passa a ser validado a cada requisicao",
              "O TTL controla quanto tempo a resolucao pode ficar em cache; valores baixos reduzem a janela de IP obsoleto."),
            q("Qual comando investiga especificamente a cadeia de certificados apresentada por um host?",
              "openssl s_client -connect host:443 -servername host",
              "dig +short host MX",
              "curl -X DELETE https://host",
              "ping -c 3 host",
              "openssl s_client abre a conexao TLS e imprime a cadeia de certificados, assunto, emissor e validade."),
        ),
        flashcards=(
            f("O que NXDOMAIN indica na resolucao de um host de API?",
              "O nome consultado nao possui registro no DNS autoritativo; nao ha IP para abrir conexao TCP."),
            f("Diferencie timeout de conexao de timeout de leitura em um cliente HTTP.",
              "Timeout de conexao limita o estabelecimento do socket; timeout de leitura limita a espera por resposta apos enviar a requisicao."),
            f("Quais metodos HTTP sao considerados idempotentes por especificacao?",
              "GET, HEAD, PUT, DELETE, OPTIONS e TRACE; POST e PATCH nao tem garantia geral de idempotencia."),
            f("Para que serve ETag em uma resposta HTTP?",
              "Identificador de versao do recurso usado com If-None-Match para revalidacao e resposta 304 Not Modified."),
            f("O que acontece no handshake TLS 1.3 antes da primeira requisicao HTTP?",
              "Cliente e servidor negociam versao e cifras, autenticam o certificado e derivam chaves de sessao para cifrar o canal."),
        ),
        exercises=(
            e("Diagnosticar falha de API por camadas",
              "Uma chamada a https://api.exemplo.com/v1/pedidos falha intermitentemente. Escreva a sequencia de comandos para separar DNS, conectividade TCP, certificado TLS e status HTTP, e descreva o que cada saida prova.",
              "# Complete os comandos de diagnostico\n",
              "dig +short api.exemplo.com A\nnc -vz api.exemplo.com 443\nopenssl s_client -connect api.exemplo.com:443 -servername api.exemplo.com </dev/null\ncurl -v --max-time 5 https://api.exemplo.com/v1/pedidos\n# Cada etapa isola DNS, porta, TLS e semantica HTTP."),
            e("Revisar politica de cache e idempotencia",
              "Desenhe cabecalhos para GET /api/produtos/{id} publico e para POST /api/pedidos que cria pedido, definindo cache, revalidacao e protecao contra reenvio duplicado.",
              "GET /api/produtos/42\nHTTP/1.1\n",
              "GET /api/produtos/42 -> Cache-Control: public, max-age=60\nETag: \"v3\"\nPOST /api/pedidos -> Idempotency-Key: <uuid>, Location: /api/pedidos/123, status 201\n# Nunca cachear a resposta autenticada sem Vary: Authorization."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Git e fluxo de trabalho",
        docs_url="https://git-scm.com/book/en/v2",
        overview=(
            "Git armazena o historico como um grafo de commits imutaveis, cada um apontando para uma arvore de "
            "arquivos e para seus pais. Branches sao apenas ponteiros moveis; merge cria um commit de uniao "
            "com dois pais, enquanto rebase reaplica commits sobre uma nova base, reescrevendo hashes. "
            "Entender esse modelo evita perder trabalho em conflitos, force push e recuperacao de commits "
            "via reflog, e permite escolher o fluxo de branch e pull request adequado ao time."
        ),
        concepts=(
            ("Objetos blob, tree e commit", "Blob guarda bytes, tree organiza caminhos e modes, commit liga arvore, pais, autor e mensagem."),
            ("Indice (staging area)", "Area intermediaria entre worktree e repositorio que define exatamente o que entrara no proximo commit."),
            ("Branch e HEAD", "Branch e um ponteiro para commit; HEAD aponta para a branch ou diretamente para um commit destacado."),
            ("Merge vs rebase", "Merge preserva o grafo original com commit de uniao; rebase copia commits para uma nova base linear."),
            ("Reflog", "Registro local de movimentacoes de HEAD e branches, util para recuperar commits aparentemente perdidos."),
            ("Pull request", "Mecanismo de revisao e integracao que compara duas branches antes de aceitar alteracoes na principal."),
        ),
        mechanism=(
            "Ao executar git commit, o Git grava objetos comprimidos e enderecados por conteudo em .git/objects, "
            "calculando o SHA-1 do conteudo. O indice mantem entradas com hash, modo e timestamp; git add "
            "atualiza esse indice a partir do worktree. git merge calcula a base comum mais proxima (merge-base) "
            "e combina as duas linhas; se as mesmas linhas divergem, marca conflitos no arquivo e exige resolucao "
            "manual seguida de git add e git commit. git rebase enumera os commits da branch atual ausentes na "
            "base, os reaplica um a um e move o ponteiro da branch. Como os hashes mudam, rebase de commits "
            "ja publicados exige coordenacao com o time."
        ),
        example=(
            "```bash\n"
            "git switch -c feature/pagamentos\n"
            "git add src/Pagamento.java && git commit -m 'feat: validar valor do pagamento'\n"
            "git fetch origin && git rebase origin/master\n"
            "git push --force-with-lease origin feature/pagamentos\n"
            "```\n\n"
            "O fluxo cria uma branch isolada, registra commits atomicos, atualiza a base com rebase local e "
            "publica com --force-with-lease, que so aceita a atualizacao se o ponteiro remoto ainda for o "
            "esperado, protegendo commits de outras pessoas."
        ),
        practices=(
            "Mantenha commits pequenos e com mensagem em Conventional Commits descrevendo a intencao.",
            "Sincronize com a branch base antes de abrir pull request e rode a suite de testes localmente.",
            "Prefira --force-with-lease a --force ao atualizar uma branch propria ja enviada.",
            "Use .gitignore para artefatos de build, segredos e arquivos gerados pelo ambiente local.",
            "Revise diffs com git diff --check e evite misturar refatoracao e mudanca de comportamento.",
        ),
        pitfalls=(
            "Executar git rebase ou reset --hard sobre commits compartilhados sem avisar o time.",
            "Commitar arquivos .env ou chaves privadas e depois apenas remove-los do HEAD sem rotacionar a credencial.",
            "Resolver conflito aceitando a propria versao sem revisar a intencao da outra branch.",
            "Trabalhar diretamente na branch principal protegida e criar historico nao revisado.",
            "Usar git add . sem inspecionar o que esta sendo incluido no indice.",
        ),
        review=(
            "Explicar a diferenca entre worktree, indice e repositorio no ciclo de um commit.",
            "Decidir quando merge e mais seguro que rebase em branch compartilhada.",
            "Recuperar um commit descartado usando git reflog e git switch -c.",
            "Descrever como --force-with-lease difere de --force na protecao do remoto.",
            "Listar os passos para resolver conflito de merge sem perder alteracoes de nenhum lado.",
        ),
        references=(
            "Pro Git (capitulos 1 a 3): modelo de objetos, branches e fluxos de colaboracao.",
            "Documentacao oficial do Git: git-rebase, git-merge e git-reflog.",
            "GitHub Docs: sobre pull requests e protecao de branches.",
            "Conventional Commits: especificacao para mensagens de commit legiveis.",
        ),
        questions=(
            q("O que exatamente e o indice (staging area) no Git?",
              "Area intermediaria que registra o snapshot que entrara no proximo commit",
              "Copia remota usada apenas durante git clone",
              "Registro de conflitos gerados por git mergetool",
              "Lista de tags ordenadas por data de criacao",
              "git add atualiza o indice; git commit cria o objeto commit a partir do conteudo do indice, nao necessariamente do worktree."),
            q("Qual diferenca fundamental entre git merge e git rebase?",
              "Merge cria commit de uniao preservando historico; rebase reaplica commits sobre outra base",
              "Merge so funciona localmente; rebase so funciona com branches remotas",
              "Merge reescreve hashes; rebase nunca altera hashes",
              "Merge apaga a branch fonte; rebase a mantem",
              "Rebase gera novos commits com novos hashes, por isso nao deve reescrever historico ja compartilhado."),
            q("Qual opcao protege melhor uma branch propria ja enviada ao reescrever seu historico?",
              "git push --force-with-lease",
              "git push --force",
              "git push --tags",
              "git push --set-upstream",
              "--force-with-lease verifica se o ref remoto continua no valor esperado antes de sobrescrever, evitando destruir commits de terceiros."),
            q("Como recuperar um commit que parecia ter sido perdido apos git reset --hard?",
              "Consultar git reflog e criar branch ou checkout apontando para o hash anterior",
              "Executar git gc --prune=now para reconstruir o historico",
              "Recriar o repositorio com git init e reimportar arquivos",
              "Usar git stash pop, pois reset --hard salva automaticamente no stash",
              "O reflog mantem referencias locais de movimentacoes de HEAD por um periodo, permitindo recuperar o SHA do commit."),
            q("O que git merge-base calcula?",
              "O ancestor comum mais proximo das duas branches envolvidas no merge",
              "O commit mais recente de toda a historia do repositorio",
              "A soma de linhas adicionadas entre dois commits",
              "O hash do maior blob armazenado no indice",
              "A base comum e usada pelo merge de tres vias para determinar o que cada lado alterou."),
            q("Qual pratica evita vazamento de segredos ao usar Git em um projeto backend?",
              "Manter segredos fora do repositorio em cofre ou variaveis de ambiente e rotacionar credenciais expostas",
              "Adicionar o arquivo .env ao .gitignore depois de te-lo commitado",
              "Codificar a senha em base64 dentro do application.properties",
              "Usar git rebase para reescrever o commit sem rotacionar a chave",
              "Remover o arquivo do HEAD nao apaga o objeto do historico; credencial exposta precisa ser rotacionada."),
            q("Em um fluxo de pull request, qual sequencia reduz conflitos e surpresas na integracao?",
              "Atualizar a branch base, resolver conflitos localmente, rodar testes e abrir PR",
              "Abrir PR antes de atualizar e resolver conflitos diretamente na branch principal",
              "Fazer merge da principal sem rodar testes e corrigir depois na producao",
              "Rebasear a branch principal sobre a feature para manter o grafo linear",
              "Sincronizar com a base e validar antes do PR mantem a branch principal estavel e a revisao previsivel."),
            q("O que HEAD representa quando o repositorio esta em estado detached?",
              "Um ponteiro direto para um commit especifico, sem branch associada",
              "Um ponteiro para o ultimo tag anotado do repositorio",
              "O estado do indice antes de git add",
              "A ultima branch excluida pelo coletor de lixo",
              "HEAD detachado aponta diretamente para um SHA; novos commits nao movem nenhuma branch ate que uma seja criada."),
        ),
        flashcards=(
            f("Quais sao os tres areas de trabalho principais do Git?",
              "Worktree (arquivos editaveis), indice/staging (snapshot preparado) e repositorio (.git/objects com commits e arvores)."),
            f("Por que nao devemos rebasear commits ja publicados em branch compartilhada?",
              "Porque o rebase cria novos hashes e obriga todos os colaboradores a reconciliar historicos divergentes."),
            f("O que faz git push --force-with-lease?",
              "Atualiza o ref remoto apenas se ele ainda apontar para o commit esperado localmente, protegendo trabalho alheio."),
            f("Como o Git resolve merge de tres vias?",
              "Compara base comum, versao local e versao remota; alteracoes em linhas distintas sao combinadas e divergencias viram conflito."),
            f("Para que serve git reflog?",
              "Registra movimentacoes de HEAD e refs no repositorio local, permitindo recuperar commits apos reset ou rebase."),
        ),
        exercises=(
            e("Resolver conflito de merge preservando ambas as mudancas",
              "Descreva o procedimento completo para resolver um conflito entre feature e master quando ambas alteraram o mesmo metodo, incluindo comandos e verificacao final.",
              "$ git switch feature\n$ git merge master\n# CONFLICT (content)\n",
              "1) Inspecionar git diff e as duas secoes do conflito.\n2) Editar o arquivo combinando a logica das duas branches.\n3) git add <arquivo> && git commit.\n4) Rodar mvn test antes de abrir PR.\nNunca usar 'git checkout --ours' as cegas."),
            e("Recuperar commit apos reset --hard",
              "Um desenvolvedor executou git reset --hard HEAD~2 em uma branch local e quer restaurar exatamente os dois commits removidos. Escreva os comandos seguros.",
              "$ git reflog\n",
              "$ git reflog\n# localizar o SHA do commit anterior ao reset\n$ git switch -c recuperacao <SHA>\n$ git diff master..recuperacao\n# so depois integrar com merge ou cherry-pick revisado"),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Java moderno e orientacao a objetos",
        docs_url="https://dev.java/learn/",
        overview=(
            "Java moderno combina tipagem estatica e bytecode na JVM com recursos que reduzem cerimonia: "
            "records para agregados imutaveis, sealed classes para hierarquias fechadas, generics para "
            "seguranca de tipo em colecoes, Optional para ausencia explicita e streams para transformacoes "
            "declarativas. A orientacao a objetos continua apoiada em encapsulamento, polimorfismo e "
            "composicao, mas a imutabilidade e a injecao de dependencia tornam o codigo mais previsivel "
            "e mais facil de testar em servicos concorrentes."
        ),
        concepts=(
            ("Record", "Classe imutavel com componentes final, construtor canonico, acessores, equals, hashCode e toString gerados."),
            ("Sealed class/interface", "Restringe quais tipos podem implementar ou estender a hierarquia, permitindo exhaustive pattern matching."),
            ("Generics e type erasure", "Parametros de tipo sao verificados em compilacao e apagados em runtime, com wildcards ? extends e ? super."),
            ("Optional", "Container de valor possivelmente ausente que obriga o chamador a tratar o caso vazio explicitamente."),
            ("Encapsulamento", "Estado privado exposto por comportamento, preservando invariantes independentemente da implementacao."),
            ("Composicao sobre heranca", "Delegar a colaboradores reduz acoplamento e evita a fragilidade de hierarquias profundas."),
        ),
        mechanism=(
            "O javac compila classes em bytecode .class executado pela JVM, que verifica tipos, carrega classes "
            "por class loader e compila metodos quentes via JIT. A memoria se divide em heap (objetos), stack "
            "de threads (frames e variaveis locais) e metaspace (metadados); o coletor de lixo reclama objetos "
            "sem referencia alcancavel. Records geram campos final e metodos no bytecode, enquanto lambdas usam "
            "invokedynamic. Generics sao checados pelo compilador e sofrem erasure, motivo pelo qual T.class "
            "nao existe em runtime e exige Class<T> explicito em APIs de desserializacao."
        ),
        example=(
            "```java\n"
            "public sealed interface Pagamento permits Pix, Cartao {}\n"
            "public record Pix(String chave, long centavos) implements Pagamento {\n"
            "    public Pix {\n"
            "        if (chave == null || chave.isBlank() || centavos <= 0) {\n"
            "            throw new IllegalArgumentException(\"pix invalido\");\n"
            "        }\n"
            "    }\n"
            "}\n"
            "long valor(Pagamento p) = switch (p) { case Pix x -> x.centavos(); case Cartao c -> c.centavos(); };\n"
            "```\n\n"
            "O construtor canonico do record valida invariantes antes da atribuicao dos campos final; a "
            "interface sealed permite que o switch cubra todos os subtipos sem branch default."
        ),
        practices=(
            "Prefira records imutaveis para DTOs e value objects de dominio com validacao no construtor.",
            "Feche hierarquias com sealed quando o conjunto de variantes e conhecido e estavel.",
            "Use List.copyOf/Map.copyOf ao expor colecoes internas para impedir mutacao externa.",
            "Trate Optional como valor de retorno, nunca como campo de entidade nem parametro de metodo.",
            "Injete dependencias por construtor e mantenha classes de dominio livres de anotacoes de framework.",
        ),
        pitfalls=(
            "Retornar a lista interna mutavel de um agregado e permitir que clientes quebrem invariantes.",
            "Comparar valores com == em vez de equals em objetos ou usar double para valores monetarios.",
            "Abusar de Optional.get() sem isPresent, trocando NullPointerException por NoSuchElementException.",
            "Criar herancas profundas para reutilizar pequenos trechos de codigo em vez de compor colaboradores.",
            "Ignorar type erasure e esperar que List<String> e List<Integer> tenham classes distintas em runtime.",
        ),
        review=(
            "Justificar onde um record substitui uma classe mutavel com getters/setters.",
            "Explicar como sealed interfaces permitem pattern matching exhaustivo.",
            "Distinguir CHECKED e UNCHECKED exceptions e quando converter uma na outra na fronteira da API.",
            "Identificar riscos de emprestar colecoes mutaveis de um objeto de dominio.",
            "Descrever o efeito de type erasure em sobrecargas de metodos com generics.",
        ),
        references=(
            "Dev.java: tutorial de records, sealed classes, pattern matching e generics.",
            "Effective Java (Joshua Bloch): itens sobre imutabilidade, equals/hashCode e composicao.",
            "JEP 409 (Sealed Classes) e JEP 441 (Pattern Matching for switch).",
            "Oracle Java Language Specification: capitulos sobre tipos genericos e erasure.",
        ),
        questions=(
            q("Qual caracteristica garante que um record Java nao tenha seus componentes alterados apos construcao?",
              "Campos final gerados com acessores sem setters e construtor canonico unico",
              "Anotacao @Immutable verificada pela JVM em tempo de execucao",
              "Uso obrigatorio de synchronized em todos os metodos gerados",
              "Armazenamento dos componentes em metaspace instead of heap",
              "Record gera campos private final e nao produz setters; colecoes componentes ainda exigem copia defensiva."),
            q("Para que serve uma interface sealed em Java moderno?",
              "Restringir os tipos permitidos a implementa-la e habilitar switch exhaustivo",
              "Impedir que a interface tenha metodos default",
              "Tornar todas as implementacoes automaticamente serializaveis",
              "Executar metodos em thread virtual dedicada",
              "O modulo permits lista as implementacoes autorizadas, permitindo cobertura exhaustiva sem default."),
            q("O que e type erasure em generics Java?",
              "A remocao dos parametros de tipo pelo compilador, mantendo verificacao estatica antes da execucao",
              "A conversao automatica de List em array primitivo",
              "A substituicao de todos os generics por Object no codigo-fonte",
              "A eliminacao de imports nao usados durante o build",
              "Em runtime a classe e a mesma para List<String> e List<Integer>; checagens ocorrem em compilacao."),
            q("Qual uso de Optional e considerado adequado em uma API Java?",
              "Tipo de retorno para representar ausencia legitima de um valor",
              "Campo persistido em uma entidade JPA para coluna nullable",
              "Parametro obrigatorio de um metodo de dominio",
              "Substituto de colecao vazia em listas de resultados",
              "Optional foi desenhado para retorno; para colecoes prefira lista vazia e para persistencia use campos nullable."),
            q("Qual problema uma classe de dominio sofre ao expor diretamente sua List<Item> interna?",
              "Clientes podem adicionar ou remover itens e violar invariantes do agregado",
              "A lista deixa de suportar iteracao com for-each",
              "O compilador passa a exigir synchronized no getter",
              "A JVM desativa o coletor de lixo para a lista",
              "Expor a referencia mutavel permite alterar estado sem passar pelos metodos que validam regras de negocio."),
            q("Qual alternativa reduz acoplamento quando duas classes precisam de comportamento compartilhado?",
              "Compor um colaborador injetado em vez de criar heranca profunda",
              "Copiar os metodos para cada classe para evitar dependencias",
              "Transformar todas as classes em static utility classes",
              "Usar reflexao para chamar metodos privados da outra classe",
              "Composicao mantem fronteiras explicitas e evita fragilidade de hierarquias rigidas."),
            q("Onde a verificacao de invariantes deve ocorrer em um value object imutavel?",
              "No construtor canonico, antes de concluir a atribuicao dos campos",
              "Apenas na camada de controller ao receber JSON",
              "Em um metodo validate() que o chamador deve lembrar de invocar",
              "Somente no banco de dados por constraint SQL",
              "Validar no construtor garante que nenhuma instancia invalida possa existir, independentemente da origem."),
            q("Qual afirmativa sobre lambdas e invokedynamic e correta?",
              "Lambdas sao compiladas para invokedynamic permitindo implementacao flexivel pela JVM",
              "Lambdas sempre criam uma classe anonima concreta por ponto de codigo",
              "Lambdas so podem ser usadas em interfaces com varios metodos abstratos",
              "Lambdas desabilitam o JIT e impedem otimizacao",
              "A JVM usa invokedynamic para ligar a funcionalidade de forma eficiente e evolutiva."),
        ),
        flashcards=(
            f("O que o construtor canonico de um record garantir?",
              "E o unico ponto de inicializacao dos componentes, ideal para validar invariantes antes de criar a instancia imutavel."),
            f("Quando usar sealed classes?",
              "Quando todas as variantes de um dominio sao conhecidas e o codigo se beneficia de switch exhaustivo."),
            f("Por que nao usar Optional como campo de entidade JPA?",
              "Optional nao e serializavel nem pensado para persistencia; use coluna nullable e converta na fronteira da consulta."),
            f("O que significa programar para interfaces em vez de implementacoes?",
              "Depor de contratos abstratos para permitir troca de implementacao e testes com mocks sem alterar consumidores."),
            f("Qual a diferenca entre polimorfismo e sobrecarga?",
              "Polimorfismo despacha comportamento em runtime pelo tipo dinamico; sobrecarga e resolvida em tempo de compilacao pelos argumentos."),
        ),
        exercises=(
            e("Modelar value object imutavel com validacao",
              "Crie um record Dinheiro com moeda ISO e centavos, garantindo centavos positivos e moeda nao vazia, e um metodo somar que so aceita a mesma moeda.",
              "public record Dinheiro(String moeda, long centavos) {}\n",
              "public record Dinheiro(String moeda, long centavos) {\n"
              "  public Dinheiro {\n"
              "    if (moeda == null || moeda.isBlank() || centavos <= 0) throw new IllegalArgumentException();\n"
              "  }\n"
              "  public Dinheiro somar(Dinheiro outro) {\n"
              "    if (!moeda.equals(outro.moeda)) throw new IllegalArgumentException(\"moedas diferentes\");\n"
              "    return new Dinheiro(moeda, Math.addExact(centavos, outro.centavos));\n"
              "  }\n"
              "}"),
            e("Refatorar heranca para composicao",
              "Uma classe Notificacao herdava de EmailService e Sobrescrevia enviar() apenas para formatar texto. Proponha a refatoracao com composicao e injecao de dependencia.",
              "class Notificacao extends EmailService { @Override void enviar(String msg) { ... } }\n",
              "interface Canal { void enviar(String mensagem); }\n"
              "class Notificacao { private final Canal canal; Notificacao(Canal canal) { this.canal = canal; }\n"
              "  void enviarFormatado(String texto) { canal.enviar(\"[AVISO] \" + texto); } }\n"
              "# A formatacao e responsabilidade da notificacao, transporte fica no canal."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="SQL e modelagem relacional",
        docs_url="https://www.postgresql.org/docs/current/",
        overview=(
            "Bancos relacionais armazenam dados em tabelas com chaves, restricoes e transacoes ACID, permitindo "
            "consultas declarativas otimizadas pelo planejador. Modelar bem significa escolher granularidade "
            "de entidades, normalizar ate reduzir anomalias de escrita e criar indices alinhados aos filtros "
            "reais, sem transformar o esquema em uma copia rigida do codigo. Em backend, a maioria dos "
            "incidentes de performance nasce de joins sem indice, N+1 queries ou transacoes longas que retem locks."
        ),
        concepts=(
            ("Chave primaria e estrangeira", "PK identifica a linha e FK obriga referencia valida, podendo cascadar ou bloquear exclusoes."),
            ("Normalizacao", "Organizar colunas para eliminar redundancia e anomalias de insercao, atualizacao e exclusao."),
            ("Indice composto", "Arvore B ordenada por colunas; o prefixo mais a esquerda determina quais filtros e ORDER BY ele atende."),
            ("JOIN INNER e LEFT", "INNER devolve apenas correspondencias; LEFT preserva todas as linhas da esquerda com NULL a direita."),
            ("Transacao ACID", "Atomicidade, Consistencia, Isolamento e Durabilidade agrupam escritas em uma unidade confiavel."),
            ("EXPLAIN ANALYZE", "Mostra o plano escolhido, estimativa vs realidade, tipo de varredura e tempo de cada no."),
        ),
        mechanism=(
            "Ao receber um SELECT, o parser valida a sintaxe e o rewriter aplica regras e permissoes. O "
            "otimizador gera planos alternativos usando estatisticas de cardinalidade, escolhendo entre "
            "seq scan, index scan, bitmap heap scan e hash/merge join. O executor le paginas do buffer pool "
            "(ou disco), aplica filtros, juncoes e agregacoes e devolve tuplas. Em escritas, o WAL registra "
            "a mudanca antes de confirmar a transacao, e o gerenciador de locks aplica o nivel de isolamento "
            "para evitar dirty read, non-repeatable read ou phantom read conforme configurado."
        ),
        example=(
            "```sql\n"
            "CREATE INDEX idx_pedidos_cliente_status_data\n"
            "  ON pedidos (cliente_id, status, criado_em DESC);\n\n"
            "EXPLAIN ANALYZE\n"
            "SELECT id, total_centavos FROM pedidos\n"
            " WHERE cliente_id = 42 AND status = 'ABERTO'\n"
            " ORDER BY criado_em DESC LIMIT 20;\n"
            "```\n\n"
            "O indice composto atende os dois filtros por igualdade e a ordenacao decrescente sem sort "
            "extra; `EXPLAIN ANALYZE` confirma se o planejador realmente escolheu Index Scan e se a "
            "estimativa de linhas esta proxima da contagem real."
        ),
        practices=(
            "Modele a partir de consultas e invariantes reais, nao apenas de classes Java.",
            "Crie indices compostos na ordem igualdade -> intervalo -> ordenacao e remova indices sem uso.",
            "Use parametrizacao de consultas e nunca concatene entrada do usuario em SQL.",
            "Mantenha transacoes curtas, sem chamadas de rede ou espera de usuario no meio.",
            "Monitore slow queries e reavalie estatisticas apos cargas em massa.",
        ),
        pitfalls=(
            "Aplicar SELECT * e carregar colunas de texto grande sem necessidade, inflando I/O e rede.",
            "Criar um indice isolado para cada coluna e esperar que o banco combine todos com eficiencia.",
            "Confundir INNER e LEFT JOIN e perder linhas que deveriam aparecer com valores nulos.",
            "Usar funcao sobre a coluna indexada no WHERE (por exemplo DATE(criado_em)) e anular o indice.",
            "Deixar transacoes abertas durante processamento externo, retendo locks e causando timeouts.",
        ),
        review=(
            "Explicar quando normalizar e quando desnormalizar com base em padroes de leitura.",
            "Ler um plano EXPLAIN e identificar seq scan, sort e estimativa incorreta.",
            "Definir a ordem de colunas de um indice composto para um filtro e ORDER BY concretos.",
            "Diferenciar os niveis de isolamento e as anomalias que cada um permite.",
            "Escrever uma query parametrizada segura contra injecao SQL.",
        ),
        references=(
            "PostgreSQL Documentation: indexes, queries, MVCC e transaction isolation.",
            "Use The Index, Luke!: guia pratico de indices compostos e planos de execucao.",
            "PostgreSQL Wiki: don't use SELECT * e boas praticas de schema.",
            "SQL Standard e documentacao do mecanismo escolhido para restricoes e FKs.",
        ),
        questions=(
            q("Em um indice composto (cliente_id, status, criado_em), qual condicao favorece o uso eficiente do indice?",
              "Filtrar cliente_id e status por igualdade e ordenar por criado_em",
              "Filtrar apenas criado_em e ordenar por status",
              "Aplicar funcao DATE() sobre criado_em antes de comparar",
              "Usar OR entre colunas sem estatisticas atualizadas",
              "O prefixo mais a esquerda deve aparecer nos predicados; igualdade nas primeiras colunas permite usar a ordenacao seguinte."),
            q("Qual diferenca pratica entre INNER JOIN e LEFT JOIN?",
              "LEFT preserva linhas da tabela esquerda mesmo sem correspondencia, preenchendo NULL a direita",
              "INNER preserva todas as linhas da esquerda e descarta as da direita",
              "LEFT so retorna linhas quando ha correspondencia nas duas tabelas",
              "INNER adiciona automaticamente um indice na coluna de juncao",
              "LEFT JOIN e outer join: linhas sem match continuam no resultado com NULL nas colunas da direita."),
            q("O que ACID garante em uma transacao relacional?",
              "Atomicidade, consistencia, isolamento e durabilidade das operacoes agrupadas",
              "Acesso concorrente sem locks e sem custo de coordenacao",
              "Replicacao automatica entre regioes com latencia zero",
              "Criacao automatica de indices para toda chave estrangeira",
              "ACID define as propriedades que tornam a transacao uma unidade confiavel mesmo diante de falhas."),
            q("Por que concatenar parametros de entrada diretamente em uma string SQL e perigoso?",
              "Permite SQL injection e impede reuso do plano preparado pelo banco",
              "Torna a consulta mais lenta apenas em ambiente de teste",
              "O banco passa a exigir commit manual de toda consulta",
              "Anula a restricao de chave estrangeira da tabela",
              "Parametrizacao separa dados de codigo, bloqueando injecao e permitindo cache de planos."),
            q("Qual comando mostra o plano real de execucao com tempos e contagens reais?",
              "EXPLAIN ANALYZE",
              "CREATE INDEX CONCURRENTLY",
              "BEGIN TRANSACTION READ ONLY",
              "GRANT SELECT ON ALL TABLES",
              "EXPLAIN ANALYZE executa a consulta e reporta estimativa versus linhas reais e tempo de cada etapa."),
            q("Qual problema e causado por aplicar uma funcao a uma coluna indexada no WHERE?",
              "O planejador pode deixar de usar o indice e fazer varredura sequencial",
              "O indice e removido permanentemente do esquema",
              "A coluna passa a aceitar valores nulos",
              "A transacao e automaticamente marcada como somente leitura",
              "Expressoes sobre a coluna impedem o casamento direto com a chave do indice, a menos que exista indice de expressao."),
            q("Qual pratica reduz a contencao de locks em transacoes de escrita?",
              "Manter a transacao curta e nao fazer chamadas externas antes do commit",
              "Abrir a transacao no inicio do dia e commitar apenas ao final",
              "Desativar o WAL para ganhar velocidade",
              "Usar SELECT * em todas as etapas para aquecer o cache",
              "Quanto menor a duracao da transacao, menor a janela em que locks bloqueiam outras sessoes."),
            q("Quando desnormalizar um modelo relacional pode ser justificavel?",
              "Quando consultas de leitura intensa exigem evitar joins caros e ha mecanismo de consistencia controlada",
              "Sempre que ha chave estrangeira no esquema",
              "Para eliminar a necessidade de chave primaria",
              "Quando se deseja impedir atualizacoes concorrentes",
              "Desnormalizacao e trade-off explicito de custo de escrita e consistencia em favor de leitura."),
        ),
        flashcards=(
            f("O que o prefixo mais a esquerda de um indice composto determina?",
              "Quais predicados de igualdade e ordenacao o indice consegue atender de forma eficiente."),
            f("O que significa ACID em bancos de dados?",
              "Atomicidade, Consistencia, Isolamento e Durabilidade: propriedades de uma transacao confiavel."),
            f("Quando LEFT JOIN produz NULL nas colunas da direita?",
              "Quando nao existe linha correspondente na tabela direita para uma linha preservada da esquerda."),
            f("Para que serve EXPLAIN ANALYZE?",
              "Executa a consulta e exibe plano escolhido, estimativas de cardinalidade e tempos reais de execucao."),
            f("Por que transacoes longas aumentam timeouts em producao?",
              "Retem locks e versoes antigas por mais tempo, bloqueando escritas concorrentes e inflando MVCC."),
        ),
        exercises=(
            e("Projetar indice para consulta de pedidos",
              "Dada a consulta de pedidos abertos de um cliente ordenados por data mais recente, proponha o indice composto e explique como verificar o plano.",
              "SELECT id FROM pedidos WHERE cliente_id = ? AND status = 'ABERTO' ORDER BY criado_em DESC LIMIT 10;\n",
              "CREATE INDEX idx_pedidos_cliente_status_criado ON pedidos(cliente_id, status, criado_em DESC);\n"
              "EXPLAIN ANALYZE <consulta>;\n# Verificar Index Scan sem Sort e estimativa proxima de 10 linhas."),
            e("Corrigir consulta que ignora indice",
              "Uma consulta com WHERE DATE(criado_em) = '2026-12-30' faz seq scan. Reescreva para intervalo meio aberto e justifique.",
              "SELECT count(*) FROM eventos WHERE DATE(criado_em) = '2026-12-30';\n",
              "SELECT count(*) FROM eventos\n"
              " WHERE criado_em >= TIMESTAMP '2026-12-30 00:00:00'\n"
              "   AND criado_em <  TIMESTAMP '2026-12-31 00:00:00';\n"
              "# Intervalo sobre a coluna nua permite usar indice em criado_em."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Spring Data JPA e transacoes",
        docs_url="https://docs.spring.io/spring-data/jpa/reference/",
        overview=(
            "Spring Data JPA mapeia entidades Java para tabelas via Hibernate e gera repositorios a partir "
            "de interfaces, reduzindo codigo repetitivo de persistencia. A corretude depende de entender o "
            "ciclo de vida das entidades gerenciadas, o contexto de persistencia por transacao e os limites "
            "de @Transactional: carregamento lazy fora da sessao, N+1 queries, cascadas mal configuradas e "
            "transacoes que abarcam chamadas remotas sao as fontes mais comuns de bugs e lentidao em backend."
        ),
        concepts=(
            ("EntityManager e persistencia", "Contexto de persistencia que mantem entidades gerenciadas e sincroniza mudancas no flush."),
            ("Estados de entidade", "New, managed, detached e removed; apenas managed tem alteracoes sincronizadas automaticamente."),
            ("Fetch LAZY e EAGER", "LAZY carrega sob demanda dentro da sessao; EAGER antecipa dados e pode gerar join explicito ou N+1."),
            ("@Transactional", "Delimita a transacao por proxy Spring; rollback ocorre por RuntimeException, nao por checked exception."),
            ("Dirty checking", "No flush, Hibernate compara estado gerenciado com snapshot e emite UPDATE apenas para diferencas."),
            ("Lock otimista @Version", "Coluna de versao detecta atualizacoes concorrentes e lanca OptimisticLockingFailureException."),
        ),
        mechanism=(
            "Quando um metodo @Transactional e chamado atraves do proxy Spring, o interceptor abre EntityManager "
            "e inicia transacao JDBC. Repositorios derivam consultas de nomes de metodos ou JPQL; entidades "
            "retornadas ficam managed ate o fim da transacao. Associacoes LAZY sao representadas por proxies "
            "e disparam SELECT adicionais quando acessadas. No commit, o flush executa INSERT/UPDATE/DELETE "
            "em ordem controlada, valida restricoes e publica eventos apos commit; se uma RuntimeException "
            "escapa, a transacao faz rollback. Chamar um metodo @Transactional a partir de outro metodo da "
            "mesma classe nao passa pelo proxy e portanto nao cria transacao."
        ),
        example=(
            "```java\n"
            "@Entity\n"
            "public class Pedido {\n"
            "    @Id @GeneratedValue private Long id;\n"
            "    @Version private long versao;\n"
            "    @OneToMany(mappedBy = \"pedido\", fetch = FetchType.LAZY)\n"
            "    private List<Item> itens = new ArrayList<>();\n"
            "}\n\n"
            "@Transactional(readOnly = true)\n"
            "public Pedido buscarComItens(Long id) {\n"
            "    return repository.findWithItensById(id).orElseThrow();\n"
            "}\n"
            "```\n\n"
            "O JOIN FETCH na query do repositorio carrega itens em uma unica consulta, evitando N+1, e "
            "@Version protege atualizacoes concorrentes do mesmo pedido."
        ),
        practices=(
            "Use @Transactional(readOnly = true) em consultas e transacoes de escrita curtas e explicitas.",
            "Carregue associacoes necessarias com JOIN FETCH ou @EntityGraph em vez de confiar em LAZY solto.",
            "Publique eventos de dominio apos commit para nao notificar sobre transacao que sera revertida.",
            "Prefira DTOs na fronteira da API para nao serializar entidades e proxies lazy acidentalmente.",
            "Teste persistencia com banco real ou Testcontainers para detectar consultas N+1 e restricoes.",
        ),
        pitfalls=(
            "Acessar colecao LAZY apos a transacao terminar e receber LazyInitializationException.",
            "Anotar metodos publicos de forma cascata sem perceber que chamadas internas ignoram o proxy.",
            "Retornar entidades JPA diretamente do controller e expor campos ou disparar serializacao infinita.",
            "Abrir transacao antes de chamar API externa e manter locks durante latencia de rede imprevisivel.",
            "Usar cascata REMOVE ou ALL sem analisar quais agregados realmente pertencem ao ciclo de vida.",
        ),
        review=(
            "Distinguir os quatro estados de uma entidade e quando UPDATE e emitido.",
            "Explicar por que @Transactional em metodo privado ou chamada interna nao abre transacao.",
            "Identificar N+1 em logs SQL e corrigir com JOIN FETCH ou batch fetching.",
            "Descrever como @Version Previne lost update com lock otimista.",
            "Justificar o uso de readOnly e de eventos apos commit.",
        ),
        references=(
            "Spring Data JPA Reference: repositorios derivados, @EntityGraph e auditing.",
            "Hibernate User Guide: estado de entidades, flush, lazy loading e caching.",
            "Spring Framework Reference: propagacao de @Transactional e rollback rules.",
            "Vlad Mihalcea / High-Performance Java Persistence: N+1 e locks.",
        ),
        questions=(
            q("Por que uma chamada a metodo @Transactional dentro da mesma classe nao inicia transacao?",
              "Porque a invocacao nao passa pelo proxy Spring que intercepta a anotacao",
              "Porque @Transactional so funciona em metodos static",
              "Porque o JPA desativa transacoes quando ha @Entity no mesmo pacote",
              "Porque transacoes so podem ser abertas em controllers REST",
              "O Spring aplica transacoes via AOP proxy; chamadas self-invocation burlam o proxy."),
            q("Qual excecao dispara rollback por padrao em um metodo @Transactional?",
              "RuntimeException nao capturada",
              "IOException declarada como checked exception",
              "Qualquer mensagem de log WARN",
              "Retorno de Optional.empty()",
              "Por padrao o Spring faz rollback em RuntimeException e Error; checked exceptions exigem rollbackFor."),
            q("O que e o problema N+1 queries em Spring Data JPA?",
              "Uma consulta para a lista principal mais uma consulta adicional por entidade ao acessar associacao lazy",
              "Um unico SELECT com mais de um join externo",
              "A repeticao automatica de uma query apos rollback",
              "A criacao de um indice para cada coluna da entidade",
              "Carregar 50 pedidos e depois iterar itens lazy gera 1 + 50 SELECTs; JOIN FETCH resolve em uma consulta."),
            q("Qual estado de uma entidade JPA permite que alteracoes sejam sincronizadas no flush?",
              "Managed",
              "Detached",
              "New ainda nao persistida",
              "Removed apos commit",
              "Somente entidades managed estao ligadas ao EntityManager e participam do dirty checking."),
            q("Para que serve a anotacao @Version em uma entidade JPA?",
              "Implementar lock otimista e detectar atualizacoes concorrentes da mesma linha",
              "Numerar automaticamente a ordem de colunas na tabela",
              "Definir a versao do schema Flyway aplicada",
              "Transformar a entidade em imutavel",
              "O JPA incrementa a versao a cada atualizacao e falha quando a versao esperada ja mudou."),
            q("Qual pratica reduz o risco de LazyInitializationException ao montar a resposta de uma API?",
              "Carregar associacoes necessarias dentro da transacao e mapear para DTO antes de retornar",
              "Aumentar o timeout do pool de conexoes",
              "Trocar todas as associacoes para FetchType.EAGER",
              "Desabilitar o dirty checking globalmente",
              "DTOs fechados evitam serializacao de proxies fora da sessao e tornam o contrato explicito."),
            q("Por que @Transactional(readOnly = true) e util em metodos de consulta?",
              "Sinaliza ao JPA e ao driver que nao havera escrita, permitindo otimizacoes e consistencia de snapshot",
              "Impede qualquer SELECT na transacao",
              "Forca rollback ao final mesmo sem excecao",
              "Cria uma nova tabela temporaria para cada consulta",
              "O Hibernate evita dirty checking no flush e alguns bancos otimizam transacoes somente leitura."),
            q("Qual o risco de abrir @Transactional antes de chamar um servico externo lento?",
              "Locks e conexoes do pool ficam retidos durante toda a latencia da rede",
              "O servico externo passa a herdar a transacao JDBC",
              "O rollback e desabilitado automaticamente",
              "O EntityManager e fechado antes da chamada",
              "Transacoes devem delimitar apenas trabalho local curto; chamadas externas ficam fora ou com timeout rigoroso."),
        ),
        flashcards=(
            f("O que e dirty checking no Hibernate?",
              "No flush, o EntityManager compara entidades managed com o snapshot carregado e emite UPDATE somente para o que mudou."),
            f("Qual a diferenca entre entidade managed e detached?",
              "Managed esta associada ao EntityManager ativo e e sincronizada; detached nao e mais gerenciada e mudancas exigem merge."),
            f("Como evitar N+1 sem transformar todas associacoes em EAGER?",
              "Usar JOIN FETCH, @EntityGraph ou batch size para carregar associacoes necessarias na consulta certa."),
            f("O que @Version adiciona a uma entidade?",
              "Lock otimista: cada escrita incrementa a versao e conflitos concorrentes geram erro instead of sobrescrever silenciosamente."),
            f("Quando publicar eventos de dominio apos commit?",
              "Apos o commit da transacao, usando @TransactionalEventListener(phase = AFTER_COMMIT), para nao disparar efeitos de transacoes revertidas."),
        ),
        exercises=(
            e("Eliminar N+1 em listagem de pedidos",
              "Um endpoint lista 100 pedidos e depois acessa pedido.getItens() para somar total, gerando 101 SELECTs. Proponha a query de repositorio e o mapeamento para DTO.",
              "List<Pedido> pedidos = repository.findAll();\n",
              "@Query(\"select distinct p from Pedido p left join fetch p.itens\")\n"
              "List<Pedido> findAllWithItens();\n"
              "# Mapear para DTO dentro de @Transactional(readOnly = true) com total calculado em memoria."),
            e("Corrigir transacao com chamada externa",
              "Um metodo @Transactional busca pedido, chama gateway de pagamento e so depois salva status. Reorganize para reduzir tempo de lock e tratar falha da chamada.",
              "@Transactional public void cobrar(Long id) { ... gateway.cobrar(); ... }\n",
              "1) Em transacao curta, carregar dados e validar estado.\n"
              "2) Fora da transacao, chamar gateway com timeout.\n"
              "3) Abrir nova transacao curta para registrar resultado/compensacao com @Version.\n"
              "# Nunca manter locks de banco durante I/O externo."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Cache e NoSQL",
        docs_url="https://redis.io/docs/latest/",
        overview=(
            "Cache e bancos NoSQL resolvem problemas diferentes: o primeiro reduz latencia e carga em leituras "
            "frequentes reaproveitando resultados, enquanto o segundo oferece modelos de dados alternativos "
            "(documentos, chave-valor, colunas ou grafos) quando o modelo relacional nao e o melhor ajuste. "
            "Redis e tipicamente usado como cache com TTL e invalidacao explicita, e MongoDB como store de "
            "documentos com schema flexivel. A decisao deve considerar padrao de acesso, consistencia "
            "aceitavel, custo de invalidacao e recuperacao apos falha."
        ),
        concepts=(
            ("Cache-aside", "Aplicacao consulta cache; em miss le a fonte, grava no cache com TTL e devolve o valor."),
            ("TTL e eviction", "Tempo de expiracao e politica (LRU/LFU) que limitam memoria e reduzem dados obsoletos."),
            ("Cache stampede", "Muitas requisicoes simultaneas recomputam a mesma chave apos expiracao, sobrecarregando a origem."),
            ("Banco de documentos", "Agrupa dados relacionados em documentos BSON, otimizando leitura por agregado e reduzindo joins."),
            ("Consistencia eventual", "Replicas podem divergir por um periodo; leitura logo apos escrita pode retornar valor antigo."),
            ("write-through e write-behind", "Escreve no cache antes/sincronamente ou de forma assincrona na origem, com trade-offs de durabilidade."),
        ),
        mechanism=(
            "No padrao cache-aside, a chave e derivada de identificadores estaveis e da versao do contrato, "
            "por exemplo pedido:v2:42. O Redis armazena o valor serializado com EXPIRE; em caso de miss, a "
            "aplicacao consulta o banco relacional e popula o cache, usando jitter no TTL e lock distribuido "
            "ou singleflight para evitar stampede. Invalidacao ocorre na escrita do agregado, preferencialmente "
            "apos commit para nao repopular valor antigo. Em MongoDB, documentos sao organizados em colecoes "
            "com indices e replicacao por replica set, onde escritas vao ao primario e leituras podem usar "
            "secundarios com consistencia eventual."
        ),
        example=(
            "```java\n"
            "String key = \"pedido:v2:\" + id;\n"
            "PedidoDTO cached = redis.get(key, PedidoDTO.class);\n"
            "if (cached != null) return cached;\n"
            "PedidoDTO fresh = repository.findById(id).map(mapper::toDto).orElseThrow();\n"
            "redis.set(key, fresh, Duration.ofSeconds(120 + ThreadLocalRandom.current().nextInt(30)));\n"
            "return fresh;\n"
            "```\n\n"
            "O jitter de 0 a 30 segundos espalha expiracoes e reduz stampede; a chave versionada (v2) "
            "permite mudar o formato sem limpar todo o cache."
        ),
        practices=(
            "Defina TTL sempre, com jitter, e chaves versionadas por formato de payload.",
            "Invalide ou atualize o cache apos commit da escrita, nunca antes.",
            "Trate o cache como otimizacao: a aplicacao deve funcionar, com latencia maior, se ele cair.",
            "Modele documentos NoSQL pela forma de leitura e inclua campos de agregacao quando estaveis.",
            "Monitore hit rate, eviction, memoria e latencia antes e depois de inserir cache.",
        ),
        pitfalls=(
            "Cachear dados de usuario sem variar a chave por tenant ou autorizacao, causando vazamento.",
            "Deixar chaves sem TTL e depender apenas de invalidacao manual que falha em caminhos de erro.",
            "Popular cache antes do commit e deixar valor antigo voltar apos rollback ou leitura concorrente.",
            "Usar Redis como fonte de verdade para dados que nao podem ser perdidos sem replica e persistencia configurada.",
            "Traduzir tabelas relacionais 1:1 para documentos e sofrer joins applicativos e duplicidade.",
        ),
        review=(
            "Implementar cache-aside com TTL, jitter e invalidacao pos-commit.",
            "Explicar cache stampede e uma mitigacao deterministica.",
            "Escolher entre cache Redis e documento MongoDB para um caso de leitura de catalogo.",
            "Listar riscos de seguranca ao montar chaves com dados de multitenancy.",
            "Descrever como testar degradacao quando o cache fica indisponivel.",
        ),
        references=(
            "Redis Docs: expiracao, politicas de eviccao e padroes de cache.",
            "MongoDB Manual: data modeling, indices e replica sets.",
            "AWS Builders' Library: cache stampede e estrategias de invalidacao.",
            "Martin Fowler / patterns: Cache-Aside e Write-Through.",
        ),
        questions=(
            q("O que e cache stampede apos a expiracao de uma chave muito acessada?",
              "Muitas requisicoes simultaneas detectam miss e recomputam a mesma origem ao mesmo tempo",
              "O Redis remove todas as chaves por atingir limite de memoria",
              "Um documento MongoDB e replicado para varios secundarios",
              "A aplicacao troca o TTL por zero em horario de pico",
              "Sem singleflight ou jitter, a onda de misses replica a carga sobre o banco de origem."),
            q("Quando o cache deve ser invalidado em relacao ao commit da escrita?",
              "Apos o commit, para evitar que outra requisicao repopule valor antigo",
              "Antes da validacao da entrada, para liberar memoria",
              "Nunca, pois TTL sempre resolve consistencia",
              "Dentro de transacao aberta antes do UPDATE",
              "Invalidar antes do commit permite race em que leitura busca o dado velho e grava de volta no cache."),
            q("Qual pratica reduz o risco de vazamento entre tenants ao usar Redis?",
              "Incluir identificador do tenant na chave e validar autorizacao antes de cachear",
              "Usar uma chave global por tipo de recurso",
              "Armazenar o token do usuario como prefixo sem TTL",
              "Desabilitar serializacao dos valores",
              "Chaves precisam isolar o contexto de seguranca; cache nao substitui checagem de permissao."),
            q("Qual caracteristica favorece modelar um agregado como documento NoSQL?",
              "Leituras frequentes do agregado completo com poucas juncoes entre colecoes",
              "Necessidade obrigatoria de transacoes distribuidas complexas entre muitas entidades",
              "Exigencia de normalizacao rigorosa para evitar qualquer redundancia",
              "Consultas ad-hoc com joins arbitrarios em dezenas de tabelas",
              "Documentos agrupam dados acessados juntos, reduzindo custo de leitura e joins."),
            q("Para que serve jitter no TTL de chaves de cache?",
              "Espalhar expiracoes no tempo e reduzir sincronizacao de misses",
              "Aumentar o tamanho maximo do valor armazenado",
              "Trocar politica LRU por FIFO",
              "Garantir que nenhuma chave expire",
              "TTL identico faz muitas chaves expirarem juntas; jitter aleatoriza a janela de renovacao."),
            q("Qual afirmativa sobre consistencia de replicas NoSQL e correta?",
              "Leitura em secundario pode retornar versao antiga sob consistencia eventual",
              "Toda leitura em secundario e sempre linearizavel",
              "Replicas nunca divergem mesmo durante particao de rede",
              "Escritas sao aplicadas simultaneamente em todos os nos sem coordenacao",
              "Replicacao assincrona implica janela de divergencia entre primario e secundarios."),
            q("O que significa tratar o cache como otimizacao tolerante a falha?",
              "A aplicacao continua correta com latencia maior quando o cache esta indisponivel",
              "A aplicacao retorna 500 sempre que o Redis cai",
              "O banco relacional e desligado quando o cache esta ativo",
              "Todas as escritas sao descartadas se o cache nao responder",
              "Cache e camada de aceleracao; a fonte de verdade permanece acessivel e o circuito pode degradar."),
            q("Qual diferenca entre cache-aside e write-through?",
              "No cache-aside a aplicacao gerencia a carga sob demanda; no write-through a escrita atualiza cache e origem juntas",
              "No cache-aside so e possivel ler; no write-through so e possivel escrever",
              "Write-through elimina a necessidade de qualquer TTL",
              "Cache-aside grava primeiro no Redis e depois copia para o banco",
              "Write-through sincroniza a escrita com o cache no caminho da gravacao, reduzindo misses apos escrita."),
        ),
        flashcards=(
            f("Qual a sequencia do padrao cache-aside?",
              "Consultar cache; em miss ler a fonte de verdade, gravar no cache com TTL e devolver o valor."),
            f("Por que usar jitter no TTL?",
              "Para espalhar expiracoes e evitar que muitas chaves gerem misses simultaneos (stampede)."),
            f("Quando invalidar o cache apos uma atualizacao?",
              "Apos o commit da transacao, evitando que uma leitura concorrente reinsira o valor antigo."),
            f("Qual e o principal risco de seguranca em chaves de cache mal desenhadas?",
              "Servir dados de um tenant ou usuario a outro quando a chave nao inclui o contexto de isolamento."),
            f("Quando um banco de documentos pode ser mais adequado que SQL?",
              "Quando o agregado e lido como um todo, com schema variavel e poucas juncoes entre colecoes."),
        ),
        exercises=(
            e("Implementar cache-aside com protecao contra stampede",
              "Projete a leitura de configuracao de tenant em Redis com chave versionada, TTL com jitter e invalidacao apos atualizacao no banco.",
              "getConfig(tenantId) -> repository.findById(tenantId)\n",
              "key = \"tenant-config:v1:\" + tenantId\n"
              "cache-aside: get -> miss -> load DB -> set(key, value, 120s + jitter(0..30))\n"
              "update: gravar DB, commit, DEL key\n"
              "se Redis indisponivel: servir DB com fallback e log de degradacao."),
            e("Decidir entre Redis e MongoDB",
              "Um servico de catalogo faz leitura de produto completo 500x/s e atualiza estoque em lote; outro armazena eventos de auditoria com campos variaveis. Escolha a tecnologia para cada caso e justifique.",
              "Caso A: produto completo\nCaso B: eventos heterogeneos\n",
              "Caso A: Redis como cache do produto agregado (ou documento se modelo primario), com invalidacao na atualizacao.\n"
              "Caso B: MongoDB para documentos com campos variaveis e indices por tipo/periodo.\n"
              "Justificativa: padrao de leitura, flexibilidade de schema e necessidade de consistencia."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="REST, OpenAPI e validacao",
        docs_url="https://swagger.io/specification/",
        overview=(
            "Uma API REST bem desenhada expoe recursos com identificadores estaveis, usa verbos HTTP com "
            "semantica precisa e documenta contratos de entrada, saida e erro em OpenAPI. Validacao de "
            "entrada na fronteira protege o dominio de dados malformados, enquanto paginacao, status codes "
            "e versionamento permitem evoluir sem quebrar clientes. Em backend, contratos previsiveis "
            "reduzem acoplamento entre times e tornam testes de integracao e geracao de clientes muito mais confiaveis."
        ),
        concepts=(
            ("Recurso e representacao", "Identificador URI estavel (por exemplo /api/pedidos/42) e representacao JSON ou XML negociada por Accept."),
            ("Status codes semantico", "201 Created com Location, 204 No Content, 400 validacao, 401 nao autenticado, 403 sem permissao, 409 conflito."),
            ("Idempotencia e POST", "PUT/DELETE repetidos convergem; POST cria ou dispara efeito e pode exigir Idempotency-Key."),
            ("OpenAPI 3", "Especificacao declarativa de paths, schemas, parametros, respostas e seguranca, usavel para documentacao e validacao."),
            ("Paginacao por cursor", "Evita deslocamento de offset quando ha insercoes concorrentes e mantem performance em colecoes grandes."),
            ("Bean Validation", "Anotacoes como @NotBlank, @Size e @Positive aplicadas a DTOs antes de chegar ao servico de dominio."),
        ),
        mechanism=(
            "O DispatcherServlet do Spring MVC casametodo e path, desserializa o corpo JSON no DTO e dispara "
            "Bean Validation; falhas viram 400 com detalhes de campo. O controller delega ao servico e devolve "
            "ResponseEntity com status, headers e representacao; um @RestControllerAdvice centraliza traducao "
            "de excecoes de dominio para Problem Details (RFC 9457). O documento OpenAPI e gerado a partir "
            "de anotacoes ou contrato first e validado em CI contra testes de contrato, garantindo que "
            "mudancas de schema nao quebrem consumidores sem revisao."
        ),
        example=(
            "```http\n"
            "POST /api/v1/pedidos HTTP/1.1\n"
            "Content-Type: application/json\n"
            "Idempotency-Key: 7c9e6679-7425-40de-944b-e07fc1f90ae7\n\n"
            '{"clienteId": 42, "itens": [{"sku": "ABC", "quantidade": 2}]}\n\n'
            "HTTP/1.1 201 Created\n"
            "Location: /api/v1/pedidos/123\n"
            "```\n\n"
            "A chave de idempotencia protege contra reenvio por timeout; 201 com Location indica onde o "
            "novo recurso pode ser consultado, em vez de retornar 200 generico."
        ),
        practices=(
            "Valide DTOs de entrada com mensagens por campo e nunca confie apenas na validacao do navegador.",
            "Retorne status codes precisos e corpo de erro consistente com correlation id e timestamp.",
            "Versione a API por prefixo ou negociacao quando houver mudanca incompativel de contrato.",
            "Pagine colecoes com limites maximos e prefira cursor em listas atualizadas com frequencia.",
            "Mantenha OpenAPI como artefato versionado e valide a compatibilidade na pipeline de CI.",
        ),
        pitfalls=(
            "Responder 200 para qualquer resultado e obrigar o cliente a inspecionar strings de erro.",
            "Expor entidades JPA diretamente, vazando campos internos e criando serializacoes recursivas.",
            "Aceitar campos desconhecidos silenciosamente e mascarar erros de contrato do cliente.",
            "Usar offset em tabelas com escrita intensa, produzindo itens duplicados ou omitidos entre paginas.",
            "Alterar tipo de campo ou remover propriedade sem versionar e sem avisar consumidores.",
        ),
        review=(
            "Escolher status codes para criacao, conflito, validacao e ausencia de permissao.",
            "Explicar quando PUT, PATCH e POST sao apropriados para uma operacao.",
            "Descrever como Idempotency-Key evita duplicidade em POST de pagamento.",
            "Comparar paginacao por offset e por cursor sob insercoes concorrentes.",
            "Validar um documento OpenAPI contra requisicoes reais de teste.",
        ),
        references=(
            "OpenAPI Specification 3.1: paths, components/schemas e securitySchemes.",
            "RFC 9457 (Problem Details for HTTP APIs): formato consistente de erros.",
            "MDN HTTP status codes e metodos: semantica de cada codigo.",
            "Spring MVC Documentation: @Valid, @RestControllerAdvice e content negotiation.",
        ),
        questions=(
            q("Qual status HTTP e mais adequado para criacao bem-sucedida de um recurso com URI conhecida?",
              "201 Created com cabecalho Location apontando para o recurso",
              "200 OK sem cabecalho de localizacao",
              "204 No Content com corpo JSON do recurso",
              "302 Found redirecionando para a lista",
              "201 Created indica novo recurso e Location informa sua URI canonica."),
            q("Como distinguir 401 Unauthorized de 403 Forbidden em uma API REST?",
              "401 indica ausencia ou invalidade de credencial; 403 indica identidade conhecida sem permissao",
              "401 e erro de validacao de JSON; 403 e erro de banco de dados",
              "401 e usado apenas em HTTP/2; 403 apenas em HTTP/1.1",
              "Ambos indicam que o servico esta indisponivel",
              "Autenticacao falhou em 401; autorizacao negou o acesso em 403."),
            q("Qual tecnica evita duplicar um recurso quando um cliente reenvia POST apos timeout?",
              "Exigir Idempotency-Key e armazenar o resultado da primeira requisicao",
              "Trocar Content-Type para text/plain",
              "Retornar 204 mesmo quando o recurso foi criado",
              "Aumentar o tamanho do payload de resposta",
              "A chave permite ao servidor detectar a repeticao e devolver a resposta original sem executar a acao novamente."),
            q("Qual vantagem da paginacao por cursor sobre offset em colecoes com escrita frequente?",
              "Evita duplicar ou pular itens quando novos registros sao inseridos entre paginas",
              "Elimina a necessidade de indices no banco de dados",
              "Retorna todas as linhas em uma unica resposta",
              "Permite que o cliente altere registros sem autenticacao",
              "Cursor ancora a leitura em um ponto do ordenamento, estabilizando a navegacao."),
            q("Onde a validacao de entrada deve ocorrer em uma API Spring Boot?",
              "Em DTOs na fronteira HTTP, antes do servico de dominio",
              "Apenas no banco de dados apos o INSERT",
              "Somente no cliente web, pois o servidor confia no navegador",
              "Dentro da classe de entidade JPA com getters mutaveis",
              "Validar na fronteira produz 400 claro eProtege o dominio de estados invalidos."),
            q("O que um documento OpenAPI 3 descreve?",
              "Paths, metodos, parametros, schemas de requisicao/resposta e esquemas de seguranca",
              "Apenas a lista de endpoints publicos sem tipos",
              "A configuracao de variaveis de ambiente do servidor",
              "O plano de execucao de queries SQL do banco",
              "OpenAPI e contrato declarativo que viabiliza documentacao, validacao e geracao de clientes."),
            q("Qual resposta indica que a requisicao foi aceita mas o recurso conflita com estado atual?",
              "409 Conflict",
              "201 Created",
              "404 Not Found",
              "503 Service Unavailable",
              "409 sinaliza conflito de estado, por exemplo versao desatualizada ou chave unica ja existente."),
            q("Qual pratica ajuda a evoluir uma API sem quebrar clientes existentes?",
              "Versionar contratos incompativeis e manter compatibilidade ate a descontinuacao anunciada",
              "Renomear campos sem aviso e atualizar somente o frontend",
              "Remover validacao para aceitar qualquer payload antigo",
              "Alterar o significado de um codigo de status sem documentar",
              "Versionamento explicito e periodo de transicao preservam consumidores ja integrados."),
        ),
        flashcards=(
            f("O que significa 204 No Content?",
              "A operacao foi concluida com sucesso e a resposta nao deve incluir corpo (comum em DELETE)."),
            f("Qual a diferenca entre 400 e 422 em APIs REST?",
              "400 indica requisicao malformada ou invalida de forma geral; 422 indica sintaxe valida mas regra de negocio nao processavel."),
            f("Para que serve Idempotency-Key em POST?",
              "Identifica logicamente a operacao para que reenvios devolvam o resultado original sem duplicar efeitos."),
            f("O que deve conter um corpo de erro Problem Details?",
              "Tipo, titulo, status, detail, instance e correlation id, permitindo diagnostico sem vazar stack trace."),
            f("Por que nao expor entidades JPA diretamente no controller?",
              "Acopla contrato HTTP ao modelo de persistencia, risco de vazar campos e disparar serializacao de proxies lazy."),
        ),
        exercises=(
            e("Desenhar contrato de criacao de recurso",
              "Especifique metodo, path, status, headers e corpo de erro para criar pedido com itens obrigatorios e protecao contra reenvio.",
              "POST /api/v1/pedidos\n",
              "POST /api/v1/pedidos com Idempotency-Key e DTO validado -> 201 Created + Location\n"
              "400 se item sem sku/quantidade, 409 se idempotency key ja usada com payload divergente,\n"
              "Problem Details com correlation id em todo erro."),
            e("Migrar listagem para cursor",
              "Uma API de eventos usa page e size com offset e apresenta duplicatas quando novos eventos chegam. Proponha contrato por cursor e documente em OpenAPI.",
              "GET /api/v1/eventos?page=0&size=50\n",
              "GET /api/v1/eventos?limit=50&cursor=<opaque>\n"
              "Resposta: { items: [...], nextCursor: \"...\" }\n"
              "Ordenacao estavel por (criado_em DESC, id DESC); cursor codifica ultimo par observado."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Autenticacao e autorizacao",
        docs_url="https://docs.spring.io/spring-security/reference/",
        overview=(
            "Autenticacao responde quem e o chamador; autorizacao responde o que ele pode fazer. Em APIs "
            "backend, credenciais sao verificadas por senha com hash forte ou por token assinado (JWT/OIDC), "
            "e cada requisicao e avaliada contra permissoes com menor privilegio. Spring Security encadeia "
            "filtros de autenticacao, validacao de token e decisao de acesso antes do controller. Erros "
            "nessa fronteira sao criticos: tokens sem expiracao, CORS aberto, segredos em log ou confusao "
            "entre 401 e 403 abrem brechas exploraveis."
        ),
        concepts=(
            ("Autenticacao vs autorizacao", "Autenticacao prova identidade; autorizacao verifica permissoes sobre o recurso solicitado."),
            ("Hash com salt", "BCrypt ou Argon2 transformam a senha com salt e custo ajustavel; nunca armazenar senha em texto ou hash simples."),
            ("JWT e claims", "Token assinado (JWS) com iss, sub, aud, exp e scopes; assinatura nao criptografa o payload."),
            ("OAuth2 / OIDC", "OAuth2 delega acesso via fluxos e tokens; OIDC adiciona camada de identidade com ID Token e UserInfo."),
            ("RBAC e ABAC", "RBAC decidira por papeis; ABAC considera atributos como tenant, recurso e horario."),
            ("Least privilege", "Padrao negar e conceder apenas o minimo necessario, validando posse do recurso em cada endpoint."),
        ),
        mechanism=(
            "Na requisicao com Authorization: Bearer <jwt>, o filtro do Spring Security extrai o token, "
            "verifica algoritmo e assinatura contra chave publica do emissor, valida exp, iss e aud e "
            "construi um Authentication com authorities. O AuthorizationManager compara essas authorities "
            "com a regra da rota e, quando necessario, o servico confere se o recurso pertence ao tenant "
            "do chamador. Em fluxo OAuth2 com authorization code + PKCE, o cliente obtem codigo no provedor "
            "e o troca por tokens no backend; refresh tokens devem ser guardados com seguranca e rotacionados."
        ),
        example=(
            "```java\n"
            "@Bean\n"
            "SecurityFilterChain security(HttpSecurity http, JwtDecoder decoder) throws Exception {\n"
            "    return http.csrf(csrf -> csrf.disable())\n"
            "        .authorizeHttpRequests(auth -> auth\n"
            "            .requestMatchers(\"/api/pedidos/**\").hasAuthority(\"SCOPE_PEDIDOS\")\n"
            "            .anyRequest().denyAll())\n"
            "        .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.decoder(decoder)))\n"
            "        .build();\n"
            "}\n"
            "```\n\n"
            "A cadeia valida o JWT antes do controller, exige authority especifica por rota e nega por "
            "padrao qualquer caminho nao listado."
        ),
        practices=(
            "Use HTTPS obrigatorio, cookies HttpOnly/SameSite em apps web e armazenamento seguro em SPAs.",
            "Valide assinatura, algoritmo permitido, iss, aud e exp de todo JWT recebido.",
            "Aplique autorizacao em nivel de recurso (por exemplo pedido.clienteId == usuario.tenantId).",
            "Hashing de senha com BCrypt/Argon2 e custo calibrado; rotacione segredos vazados imediatamente.",
            "Limite CORS a origens explicitas, configure rate limiting e nao logue tokens ou senhas.",
        ),
        pitfalls=(
            "Confiar no payload decodificado de JWT sem verificar assinatura ou aceitar algoritmo none.",
            "Verificar apenas o papel do usuario e esquecer que ele pode acessar recurso de outro tenant.",
            "Deixar tokens com expiracao muito longa sem revogacao ou refresh rotacionado.",
            "Logar Authorization header em filtros de debug e expor credenciais em ferramentas de observabilidade.",
            "Permitir CORS com wildcard junto de credenciais e cookies de sessao.",
        ),
        review=(
            "Diferenciar 401 e 403 e explicar qual informacao cada resposta pode revelar.",
            "Listar as validacoes obrigatorias ao aceitar um JWT assinado.",
            "Descrever como autorizar acesso por posse de recurso em endpoint com ID na URL.",
            "Justificar BCrypt/Argon2 com salt em vez de SHA-256 puro para senhas.",
            "Configurar negacao por padrao em SecurityFilterChain.",
        ),
        references=(
            "Spring Security Reference: OAuth2 Resource Server, JWT e method security.",
            "OWASP Top 10: A01 Broken Access Control e A02 Cryptographic Failures.",
            "RFC 7519 (JWT) e RFC 6749 (OAuth 2.0); RFC 7636 (PKCE).",
            "OWASP Password Storage Cheat Sheet: BCrypt, Argon2 e custo de hash.",
        ),
        questions=(
            q("Um usuario autenticado tenta ler pedido de outro tenant e recebe acesso negado. Qual falha ocorreu?",
              "Autorizacao em nivel de recurso ausente, embora autenticacao tenha sido bem-sucedida",
              "Falha de assinatura do JWT",
              "Ausencia de HTTPS na conexao",
              "Hash de senha com salt insuficiente",
              "Validar apenas papel ou token nao impedido IDOR; e necessario checar posse do recurso pelo tenant."),
            q("Qual conjunto de validacoes e obrigatorio ao aceitar um JWT em um Resource Server?",
              "Assinatura com algoritmo permitido, exp, iss, aud e claims de autorizacao",
              "Apenas decodificar Base64 do payload",
              "Somente verificar se o header comeca com Bearer",
              "Confiar no campo alg informado pelo token",
              "Payload JWT e legivel por qualquer pessoa; seguranca depende da validacao criptografica e das claims."),
            q("Qual status correto quando o token esta ausente ou expirado?",
              "401 Unauthorized",
              "403 Forbidden",
              "409 Conflict",
              "422 Unprocessable Entity",
              "401 indica que a autenticacao nao pode ser estabelecida; 403 pressupoe identidade conhecida sem permissao."),
            q("Por que BCrypt ou Argon2 sao preferiveis a SHA-256 para armazenar senhas?",
              "Sao funcoes com salt e custo ajustavel, resistindo a ataques de forca bruta e tabelas precomputadas",
              "Geram senhas automaticamente para o usuario",
              "Podem ser revertidas para recuperar a senha original",
              "Sao mais rapidas e por isso mais seguras em banco de dados",
              "Hash rapido sem salt facilita rainbow tables e GPU cracking; KDFs lentos com salt elevam o custo do ataque."),
            q("O que PKCE adiciona ao fluxo OAuth2 Authorization Code?",
              "Protecao contra interceptacao do codigo de autorizacao em clientes publicos",
              "Criptografia do corpo de todas as respostas da API",
              "Armazenamento permanente da senha do usuario no navegador",
              "Eliminacao total da necessidade de refresh token",
              "Verifier e challenge vinculam o codigo ao cliente que iniciou o fluxo, impedindo uso por terceiro."),
            q("Qual pratica de CORS e compativel com autenticacao por cookies?",
              "Listar origens exatas permitidas junto de allow-credentials=true",
              "Allow-Origin: * com allow-credentials=true",
              "Permitir qualquer metodo e qualquer header sem validacao",
              "Desabilitar SameSite nos cookies de sessao",
              "Especificacao probe Access-Control-Allow-Origin: * com credenciais; origens devem ser explicitas."),
            q("Por que a regra anyRequest().denyAll() e recomendada no fim da cadeia de seguranca?",
              "Garante que nova rota nao fique acidentalmente publica por falta de regra explicita",
              "Bloqueia todo acesso inclusive a rotas ja autorizadas",
              "Desativa a validacao de CSRF",
              "Faz o servidor responder apenas 503",
              "Fail-closed evita exposicao involuntaria quando um endpoint e adicionado sem revisao de seguranca."),
            q("O que diferencia RBAC de ABAC?",
              "RBAC decide por papeis atribuidos; ABAC avalia atributos de usuario, recurso e contexto",
              "RBAC so funciona com JWT; ABAC so funciona com sessao",
              "ABAC e um sinonimo de autenticacao multi-fator",
              "RBAC nao pode ser aplicado em APIs REST",
              "ABAC permite regras como 'gerente so edita pedidos do proprio tenant em horario comercial'."),
        ),
        flashcards=(
            f("Em uma API Spring Security, como separar identificacao do chamador e concessao de permissoes?",
              "Autenticacao confirma a identidade do chamador; autorizacao decide se ele pode executar a acao sobre o recurso."),
            f("Por que JWT assinado nao deve conter dados sensiveis?",
              "JWS apenas assina e nao cifra o payload; qualquer possuidor do token pode decodificar suas claims."),
            f("O que e IDOR e como preveni-lo?",
              "Accesso a recurso de outro usuario por alterar ID na URL; prevenir com checagem de posse/tenant em cada endpoint."),
            f("O que validar antes de confiar em um token OAuth2/JWT?",
              "Assinatura, algoritmo permitido, emissor (iss), audiencia (aud), expiracao (exp) e scopes/authorities."),
            f("Por que nao logar o header Authorization?",
              "Tokens em logs ficam acessiveis a operadores e sistemas de telemetria, permitindo sequestro de sessao."),
        ),
        exercises=(
            e("Configurar autorizacao por recurso",
              "Descreva a validacao necessaria em GET /api/pedidos/{id} para impedir que um usuario leia pedido de outro tenant, mesmo com token valido e role USER.",
              "@GetMapping(\"/api/pedidos/{id}\") public Pedido get(@PathVariable Long id) { ... }\n",
              "1) Autenticar JWT e extrair tenantId/sub do token.\n"
              "2) Carregar pedido e comparar pedido.tenantId com tenantId autenticado.\n"
              "3) Se divergir, responder 403 (ou 404 para nao enumerar recursos).\n"
              "4) Negar por padrao rotas nao mapeadas."),
            e("Revisar configuracao de seguranca e CORS",
              "Uma API usa cookies SameSite=Lax e recebe requisicoes de https://app.exemplo.com. Escreva a configuracao de CORS e Justifique cada restricao.",
              "http.cors(...)\n",
              "allowedOrigins = [\"https://app.exemplo.com\"], allowCredentials = true,\n"
              "allowedMethods = [GET, POST, PUT, DELETE], allowedHeaders = [Content-Type, X-Correlation-Id].\n"
              "Nunca usar '*' com credenciais; manter CSRF ativo para autenticacao por cookie."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Testes automatizados",
        docs_url="https://junit.org/junit5/docs/current/user-guide/",
        overview=(
            "Uma suite de testes confiavel em backend combina testes unitarios rapidos de regras de dominio, "
            "testes de integracao que exercitam Spring, persistencia e transacoes, e testes de contrato que "
            "verificam a API HTTP. A piramide inverte o custo: quanto mais perto do codigo, mais rapido e "
            "barato localizar a causa de uma falha. JUnit 5 fornece extensoes e parametros, Mockito isola "
            "colaboradores externos e Testcontainers sobe dependencias reais como PostgreSQL ou Redis. "
            "Testes que dependem de clock, rede ou banco compartilhado sem isolamento geram flakiness e "
            "destruem a confianca da pipeline."
        ),
        concepts=(
            ("Piramide de testes", "Muitos testes unitarios, menos de integracao e poucos end-to-end; custo e velocidade inversos ao nivel."),
            ("Teste unitario", "Valida uma unidade de logica com colaboradores controlados, sem Spring context nem banco real."),
            ("Teste de integracao", "Exercita componentes reais juntos (Spring + JPA + H2/Testcontainers) para detectar mapeamento e SQL invalidos."),
            ("Mockito e contrato", "Mocks substituem dependencias externas; verificacoes devem focar em comportamento observavel, nao em detalhes internos."),
            ("Testcontainers", "Sobe dependencias em containers descartaveis por teste, eliminando divergencia entre H2 e PostgreSQL de producao."),
            ("Determinismo e isolamento", "Sem dependencia de ordem, horario do sistema ou estado persistido entre execucoes; usa Clock e transacao rollback."),
        ),
        mechanism=(
            "O JUnit Platform descobre testes via motores (Jupiter, Vintage) e executa ciclos de lifecycle "
            "como @BeforeEach, @AfterEach e extensoes registradas por @ExtendWith(MockitoExtension.class) ou "
            "@SpringBootTest. Em Spring Boot, @Transactional no teste faz rollback ao final, mantendo o banco "
            "limpo entre casos; para fluxos que abrem transacoes proprias usa-se limpeza explicita ou "
            "Testcontainers com RESTASSURED/MockMvc. Assertivas devem comparar estado e efeitos (status HTTP, "
            "linhas gravadas, eventos publicados), enquanto temp directories e instantes fixos eliminam "
            "variaveis ambientais. A pipeline executa unitarios em cada commit e integracao antes do merge."
        ),
        example=(
            "```java\\n"
            "@ExtendWith(MockitoExtension.class)\\n"
            "class DescontoServiceTest {\\n"
            "  @Mock Repositorio repo;\\n"
            "  @Test void aplicaDescontoSomenteAcimaDoMinimo() {\\n"
            "    when(repo.buscar(\\\"VIP\\\")).thenReturn(new Cliente(\\\"VIP\\\"));\\n"
            "    assertEquals(900, service.calcular(1000, \\\"VIP\\\"));\\n"
            "  }\\n"
            "}\\n"
            "```\\n\\n"
            "O teste fixa a entrada, controla o colaborador e afirma o resultado numerico esperado sem "
            "subir contexto Spring, executando em milissegundos e falhando com causa imediata."
        ),
        practices=(
            "Escreva primeiro o teste que reproduz o bug e confirme que ele falha antes da correcao.",
            "Prefira MockMvc ou WebTestClient para testar contrato HTTP sem subir servidor de rede real.",
            "Use @Transactional ou limpeza explicita para isolar dados e nunca compartilhe estado mutavel entre testes.",
            "Injete Clock e geradores de identificador para controlar tempo e aleatoriedade nos testes.",
            "Meca cobertura como sinal de lacunas, nao como meta cega: inclua cenarios de erro e limites.",
        ),
        pitfalls=(
            "Testar apenas o caminho feliz e deixar timeouts, rollback e conflito de versao sem cobertura.",
            "Usar mocks para tudo e nunca exercitar mapeamento JPA, constraints e transcoes reais.",
            "Depender de Thread.sleep ou de dados deixados por outro teste, produzindo falhas intermitentes.",
            "Afirmar que um metodo interno foi chamado em vez de verificar o comportamento e o estado resultante.",
            "Rodar banco de producao ou servicos compartilhados na suite, tornando os testes lentos e destrutivos.",
        ),
        review=(
            "Classificar cada teste da suite em unitario, integracao ou contrato e justificar o nivel escolhido.",
            "Escrever um teste parametrico com @ParameterizedTest para limites de valor e entradas invalidas.",
            "Explicar como @Transactional no teste evita vazamento de estado entre casos.",
            "Listar cenarios de falha externa (timeout, 5xx, payload malformado) que devem ser simulados.",
            "Diferenciar stubbing de verificacao de interacao em Mockito e quando cada uma e util.",
        ),
        references=(
            "JUnit 5 User Guide: lifecycle, extensoes, @ParameterizedTest e @Nested.",
            "Mockito Documentation: stubbing, argument matchers e verificacao de comportamento.",
            "Testcontainers for Java: JUnit 5 integration e modulos PostgreSQL/Redis.",
            "Spring Boot Testing Reference: @SpringBootTest, @DataJpaTest e MockMvc.",
        ),
        questions=(
            q("Um teste de servico de dominio precisa validar regra de desconto sem tocar em banco nem Spring. Qual nivel e mais adequado?",
              "Teste unitario com colaboradores mockados, rapido e deterministico",
              "Teste end-to-end subindo aplicacao completa e banco externo",
              "Teste de carga com mil usuarios simultaneos",
              "Teste manual executado apenas antes do deploy",
              "Regra pura de dominio nao precisa de infraestrutura; teste unitario da feedback imediato e isola a causa."),
            q("Qual problema um teste que usa Thread.sleep para esperar uma mensagem assincrona costuma causar?",
              "Flakiness: falha quando a maquina esta lenta ou espera tempo desnecessario quando esta rapida",
              "Aumento da cobertura de linhas do codigo de producao",
              "Garantia de isolamento do banco de dados entre testes",
              "Eliminacao automatica de dependencias externas",
              "Espera fixa depende de timing; prefira await/synchronization com timeout e condicao explicita."),
            q("Por que @Transactional em um teste Spring ajuda no isolamento?",
              "O teste e revertido ao final, impedindo que inserts vazem para o proximo caso",
              "Desativa o mapeamento JPA durante o teste",
              "Faz o teste rodar sem iniciar o contexto Spring",
              "Transforma todos os metodos em assincronos",
              "O rollback pos-teste devolve o banco ao estado anterior sem limpeza manual fragil."),
            q("Qual vantagem de Testcontainers sobre H2 em memoria para testar persistencia?",
              "Executa o mesmo motor de banco da producao, revelando dialetos, constraints e SQL incompativeis",
              "Elimina a necessidade de escrever queries SQL nos testes",
              "Garante que nenhum teste precise de containers ou Docker",
              "Substitui automaticamente transacoes por autocommit",
              "H2 aceita sintaxe que PostgreSQL rejeita; container com o motor real reduz surpresas em producao."),
            q("Em Mockito, qual a diferenca entre stubbing e verify?",
              "Stubbing define o retorno de uma chamada; verify confere que a interacao ocorreu",
              "Stubbing apaga dados do banco; verify cria mocks automaticamente",
              "Ambos servem apenas para medir cobertura de codigo",
              "Verify substitui a necessidade de assertivas sobre o resultado",
              "when(...).thenReturn(...) prepara oCollaborator; verify(...) checa efeitos de interacao."),
            q("Qual pratica torna um teste de logica dependente de data repetivel?",
              "Injetar um Clock controlado e fixar o instante no teste",
              "Chamar LocalDate.now() diretamente na classe de producao",
              "Aumentar o timeout do teste para 30 segundos",
              "Executar a suite sempre no mesmo fuso horario do servidor",
              "Clock injetado permite simular meia-noite, fim de mes e feriados sem depender do relogio real."),
            q("Qual afirmativa sobre cobertura de testes e correta?",
              "Baixa cobertura indica lacunas, mas alta cobertura nao garante que os cenarios certos foram testados",
              "100 por cento de cobertura elimina todos os bugs de producao",
              "Cobertura mede apenas quantos testes existem no repositorio",
              "Cobertura so pode ser medida em testes end-to-end",
              "Cobertura e sinal quantitativo; a qualidade dos casos e dos limites testados e qualitativa."),
            q("Como testar uma API REST sem abrir porta de rede real no teste?",
              "Usar MockMvc ou WebTestClient sobre o contexto Spring",
              "Iniciar o servidor Tomcat em porta aleatoria e chamar curl",
              "Desabilitar o DispatcherServlet durante o teste",
              "Substituir o controller por um mock estatico",
              "MockMvc exercita roteamento, serializacao e filtros HTTP sem socket de rede."),
        ),
        flashcards=(
            f("O que define a piramide de testes em backend?",
              "Base larga de testes unitarios rapidos, camada intermediaria de integracao e topo estreito de end-to-end, equilibrando custo e confianca."),
            f("Por que evitar Thread.sleep em testes automatizados?",
              "Porque introduce espera fixa e nao deterministica; use sincronizacao por condicao com timeout, como Awaitility."),
            f("O que @Transactional faz em um metodo de teste Spring?",
              "Reverte as alteracoes de banco ao final do teste, isolando casos sem apagar dados deSetup compartilhado."),
            f("Quando Testcontainers e mais adequado que H2 em memoria?",
              "Quando o teste depende de sintaxe, constraints ou extensoes do motor real usado em producao, como PostgreSQL."),
            f("Qual a diferenca entre mock e stub?",
              "Stub fornece resposta previsivel a uma chamada; mock registra interacoes para verificar se chamadas esperadas ocorreram."),
        ),
        exercises=(
            e("Escrever teste unitario com limites e erro",
              "Crie testes JUnit 5 para uma funcao que converte centavos para reais e rejeita valores negativos, cobrindo zero, positivo, negativo e limites de arredondamento.",
              "class MoedaTest { // adicione os casos\\n}\\n",
              "@Test void aceitaZero() { assertEquals(0.0, Moeda.paraReais(0)); }\\n"
              "@Test void converteCentavos() { assertEquals(19.9, Moeda.paraReais(1990), 1e-9); }\\n"
              "@Test void rejeitaNegativo() { assertThrows(IllegalArgumentException.class, () -> Moeda.paraReais(-1)); }\\n"
              "# Use @ParameterizedTest para tabela de entradas e limites."),
            e("Isolar teste de integracao de persistencia",
              "Um teste de repositorio grava pedidos e o proximo caso encontra registros do anterior. Proponha o isolamento com @Transactional e explique quando usar Testcontainers.",
              "@SpringBootTest class PedidoRepositoryTest { ... }\\n",
              "Anotar a classe ou metodo com @Transactional para rollback automatico apos cada caso;\\n"
              "se o codigo sob teste abrir transacao propria ou usar mensageria assincrona, limpar tabelas\\n"
              "ou usar Testcontainers por classe com truncamento controlado entre casos."),
        ),
    ),
    NodePack(
        roadmap_slug="backend",
        title="Docker e CI/CD",
        docs_url="https://docs.docker.com/get-started/",
        overview=(
            "Containerizar um servico backend empacota codigo, runtime e dependencias em uma imagem imutavel "
            "construida camada por camada a partir de um Dockerfile. Em producao, a imagem e promovida por "
            "tag de versao ou digest atraves de um pipeline de CI/CD que executa build, testes, analise e "
            "deploy progressivo. Ao contraatar com maquinas virtuais, containers isolam processos por "
            "namespaces e cgroups sem virtualizar um sistema operacional completo, mas nao substituem "
            "configuracao de segredos, health checks, limites de memoria e observabilidade. Entender cache "
            "de camadas, non-root e imutabilidade evita imagens gigantes, builds lentos e falhas que so "
            "aparecem no ambiente de entrega."
        ),
        concepts=(
            ("Imagem e camadas", "Template somente leitura construido por instrucoes; cada RUN/COPY gera camada reutilizavel em cache."),
            ("Container", "Instancia executavel de uma imagem com filesystem writable efemero, namespaces e cgroups proprios."),
            ("Multi-stage build", "Separa stage de compilacao (JDK, Maven) do stage final (JRE enxuto), reduzindo superficie e tamanho."),
            ("Non-root e distroless", "Executar como usuario nao privilegiado e minimizar ferramentas presentes reduz impacto de exploracao."),
            ("Health check e probes", "Liveness reinicia processo travado; readiness controla quando o container recebe trafego."),
            ("Pipeline CI/CD", "Etapas automaticas de integracao e entrega: build, teste, scan, publicacao de imagem e deploy."),
        ),
        mechanism=(
            "No `docker build`, cada instrucao do Dockerfile cria uma camada em cache; copiar os arquivos de "
            "dependencia antes do codigo-fonte permite reaproveitar o download de bibliotecas quando apenas "
            "o codigo muda. O build multi-stage compila o JAR em uma imagem com Maven e copia somente o "
            "artefato para uma imagem JRE minima, rodando com USER nao-root. O orquestrador monta variables "
            "de ambiente e segredos, aplica limites de CPU/memoria e consulta /actuator/health para readiness "
            "antes de inserir o pod no balanceador. O pipeline de CI dispara no push, executa testes, publica "
            "a imagem por digest imutavel e promove o mesmo artefato de staging para producao, sem recompilar."
        ),
        example=(
            "```dockerfile\\n"
            "FROM maven:3.9-eclipse-temurin-21 AS build\\n"
            "WORKDIR /app\\n"
            "COPY pom.xml .\\n"
            "RUN mvn -B dependency:go-offline\\n"
            "COPY src ./src\\n"
            "RUN mvn -B -DskipTests package\\n\\n"
            "FROM eclipse-temurin:21-jre-alpine\\n"
            "RUN addgroup -S app && adduser -S app -G app\\n"
            "USER app\\n"
            "COPY --from=build /app/target/app.jar /app/app.jar\\n"
            "EXPOSE 8080\\n"
            "ENTRYPOINT [\\\"java\\\", \\\"-jar\\\", \\\"/app/app.jar\\\"]\\n"
            "```\\n\\n"
            "Copiar pom.xml antes de src preserva o cache de dependencias; o stage final nao contem Maven, "
            "codigo-fonte nem shell de root."
        ),
        practices=(
            "Use multi-stage build, pinne versoes de imagem por digest e execute como usuario nao-root.",
            "Declares limites de memoria/CPU e health checks de readiness e liveness no orquestrador.",
            "Promova o mesmo digest de imagem entre ambientes e nunca recompile para produzir artefato diferente.",
            "Mantenha segredos fora da imagem em cofre ou montagens do orquestrador e rotacione credenciais expostas.",
            "Execute testes e scan de vulnerabilidades no CI antes de publicar a imagem no registro.",
        ),
        pitfalls=(
            "Copiar o repositorio inteiro antes de resolver dependencias e invalidar o cache em todo commit.",
            "Rodar como root, incluir SSH/credenciais na imagem ou usar TAG mutable latest em producao.",
            "Tratar liveness igual a readiness e reiniciar instancias saudaveis durante pico de carga ou migrafao.",
            "Esperar que o container viva indefinitely com estado local, perdendo dados em reinicios e reagendamentos.",
            "Ignorar limites de memoria e deixar o JVM exceder o cgroup, causando OOMKill sem diagnostico.",
        ),
        review=(
            "Desenhar um Dockerfile multi-stage para Spring Boot com cache de dependencias e usuario nao-root.",
            "Diferenciar liveness de readiness e descrever o efeito de cada falha no balanceador.",
            "Explicar como promover o mesmo digest de imagem entre staging e producao.",
            "Listar riscos de incluir segredos ou ferramentas de debug na camada final da imagem.",
            "Configurar limites de memoria do container compativeis com o heap e metaspace da JVM.",
        ),
        references=(
            "Docker Docs: best practices for writing Dockerfiles e multi-stage builds.",
            "Kubernetes Docs: configure liveness, readiness and startup probes e resource management.",
            "GitHub Actions Docs: workflows, cache e ambientes protegidos.",
            "OWASP Container Security Cheat Sheet: non-root, image scanning e segredos.",
        ),
        questions=(
            q("Por que copiar pom.xml antes de src em um Dockerfile de Maven?",
              "Para reaproveitar o cache de camadas de dependencias quando so o codigo-fonte muda",
              "Para impedir que o Maven baixe dependencias durante o build",
              "Para que o JAR final seja gerado dentro da camada do sistema operacional",
              "Para desativar a resolucaoo de versoes transitivas",
              "Camadas posteriores sao invalidadas quando uma anterior muda; separar dependencias acelera builds incrementais."),
            q("Qual e a funcao do readiness probe em um orquestrador?",
              "Decidir se o container esta apto a receber trafego do balanceador",
              "Reiniciar o container sempre que o processo consome memoria",
              "Baixar novas imagens do registro antes do deploy",
              "Executar migracoes de schema no banco de dados",
              "Readiness remove o pod dos endpoints enquanto a aplicacao nao esteja pronta; liveness cuida de reinicio."),
            q("Qual pratica reduz a superficie de ataque de uma imagem de producao?",
              "Multi-stage build com JRE enxuto e execucao como usuario nao-root",
              "Instalar compilador, shell root e ferramentas de debug na camada final",
              "Usar a tag latest para receber correcoes automaticamente",
              "Armazenar tokens de producao em variaveis embutidas na imagem",
              "Menos pacotes e sem privilegios de root reduzem o que um atacante pode explorar ou alterar."),
            q("Por que promover o mesmo digest de imagem entre staging e producao?",
              "Garante que o artefato testado e exatamente o mesmo que sera executado em producao",
              "Permite compilar com versoes diferentes de JDK em cada ambiente",
              "Obriga o CI a repetir todos os testes apenas em producao",
              "Substitui a necessidade de health checks",
              "Promover por digest elimina divergencia de build e torna o deploy rastreavel e reversivel."),
            q("O que acontece quando uma JVM dentro de um container excede o limite de memoria do cgroup?",
              "O kernel pode encerrar o processo com OOMKill",
              "O container duplica automaticamente o limite de RAM",
              "O GC e desativado e a memoria e liberada pelo orquestrador",
              "O deploy e cancelado sem impacto no processo em execucao",
              "Cgroups impoem limites reais; flags de heap da JVM devem ser dimensionadas abaixo do limite do container."),
            q("Qual risco de usar liveness probe com threshold agressivo em horario de pico?",
              "Reiniciar instancias ainda saudaveis mas lentas, amplificando a sobrecarga",
              "Impedir a publicacao de novas imagens no registro",
              "Fazer o banco perder replicas automaticamente",
              "Desabilitar a autenticacao dos endpoints",
              "Liveness deve detectar travamento real, nao latencia temporaria; readiness e o mecanismo para tirar trafego."),
            q("Como evitar que credenciais de producao vazem pelo historico da imagem?",
              "Fornecer segredos em tempo de execucao via cofre/orquestrador e nunca COPY de arquivos .env",
              "Apagar o arquivo de segredos em um RUN posterior do Dockerfile",
              "Codificar o segredo em base64 dentro de ENV",
              "Confiar que o registro privado impede engenharia reversa das camadas",
              "Camadas anteriores continuam recuperaveis mesmo apos remocao; segredos precisam ficar fora da imagem."),
            q("Qual etapa do pipeline de CI deve rodar antes de publicar a imagem no registro?",
              "Build, testes automatizados e scan de vulnerabilidades da imagem",
              "Deploy direto em producao sem validacao",
              "Rotacao manual de credenciais do banco",
              "Exclusao de tags antigas em todos os ambientes",
              "Publicar somente artefatos validados evita promover imagens quebradas ou vulneraveis."),
        ),
        flashcards=(
            f("O que um build multi-stage resolve em um Dockerfile de backend?",
              "Separa ferramentas de compilacao do runtime final, produzindo imagem menor e com menos dependencias e privilegios."),
            f("Como liveness e readiness diferem no tratamento de trafego?",
              "Readiness controla presenca nos endpoints do balanceador; liveness decide reiniciar o container travado."),
            f("Por que nao apagar um segredo em uma camada posterior do Dockerfile?",
              "A camada anterior permanece no historico da imagem e o segredo continua recuperavel por quem obtiver a imagem."),
            f("O que significa promover uma imagem por digest?",
              "Usar o identificador criptografico imutavel do artefato testado, garantindo que producao execute exatamente o mesmo conteudo."),
            f("Por que o ORDER de COPY importa para o cache do docker build?",
              "Copiar arquivos estaveis (como pom.xml) antes dos arquivos frequentemente alterados preserva camadas reutilizaveis."),
        ),
        exercises=(
            e("Refatorar Dockerfile para multi-stage e non-root",
              "Um Dockerfile single-stage usa maven:3.9-eclipse-temurin-21, roda como root e copia todo o repositorio antes de baixar dependencias. Reescreva em multi-stage com cache de dependencias e usuario nao-root.",
              "FROM maven:3.9-eclipse-temurin-21\\nCOPY . .\\nRUN mvn package\\nCMD [\\\"java\\\", \\\"-jar\\\", \\\"/app.jar\\\"]\\n",
              "Stage build: WORKDIR /app, COPY pom.xml ., RUN mvn dependency:go-offline, COPY src ./src, RUN mvn -DskipTests package.\\n"
              "Stage runtime: FROM eclipse-temurin:21-jre-alpine, criar usuario app, USER app,\\n"
              "COPY --from=build /app/target/app.jar /app/app.jar, ENTRYPOINT java -jar /app/app.jar."),
            e("Dimensionar probes e limites para um servico Spring Boot",
              "Defina readiness, liveness e limites de memoria para um container que sobe em 20 segundos e tem picos de 800ms de latencia, explicando o risco de configurar liveness igual a readiness.",
              "resources: {}\\nlivenessProbe: {}\\nreadinessProbe: {}\\n",
              "readiness: GET /actuator/health/readiness com initialDelaySeconds=10 e periodSeconds=5;\\n"
              "liveness: GET /actuator/health/liveness com initialDelaySeconds=40 e failureThreshold=3;\\n"
              "limits.memory=1Gi com JAVA_MAX_HEAP_SIZE ~= 512m/768m.\\n"
              "Liveness agressiva durante pico de 800ms reiniciaria pods saudaveis e pioraria a carga."),
        ),
    ),
]
