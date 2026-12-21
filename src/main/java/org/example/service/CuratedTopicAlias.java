package org.example.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

/**
 * Liga os titulos dos nos do roadmap as chaves do catalogo curado (FACTS/DRILLS e
 * ContentTemplateProvider). Sem isso, seedTopic recebe o titulo especifico do no
 * (ex.: "HTTP, DNS e redes") e nao encontra a chave macro correspondente, caindo
 * no conteudo generico. Etapa K1.
 */
final class CuratedTopicAlias {

    private static final Map<String, String> BY_NORMALIZED_NODE = Map.ofEntries(
            Map.entry("http dns e redes", "Fundamentos de computação, redes e internet"),
            Map.entry("tcp ip http e tls", "Fundamentos de computação, redes e internet"),
            Map.entry("dns e roteamento", "Fundamentos de computação, redes e internet"),
            Map.entry("processos threads e memoria", "Fundamentos de computação, redes e internet"),
            Map.entry("concorrencia e paralelismo", "Fundamentos de computação, redes e internet"),
            Map.entry("git e fluxo de trabalho", "DevOps, nuvem e observabilidade"),
            Map.entry("git e colaboracao avancada", "DevOps, nuvem e observabilidade"),
            Map.entry("docker e ci cd", "DevOps, nuvem e observabilidade"),
            Map.entry("build performance e deploy", "DevOps, nuvem e observabilidade"),
            Map.entry("java moderno e orientacao a objetos", "Java"),
            Map.entry("sql e modelagem relacional", "Bancos de dados e armazenamento"),
            Map.entry("spring data jpa e transacoes", "Spring Boot"),
            Map.entry("cache e nosql", "Bancos de dados e armazenamento"),
            Map.entry("rest openapi e validacao", "Construção de APIs e comunicação entre serviços"),
            Map.entry("estado e data fetching", "Construção de APIs e comunicação entre serviços"),
            Map.entry("autenticacao e autorizacao", "Autenticação, autorização e segurança"),
            Map.entry("seguranca privacidade e custos", "Autenticação, autorização e segurança"),
            Map.entry("testes automatizados", "Testes automatizados"),
            Map.entry("testes de frontend", "Testes automatizados"),
            Map.entry("html semantico e acessibilidade", "Linguagem de programação e estrutura de código"),
            Map.entry("css moderno e layout responsivo", "Linguagem de programação e estrutura de código"),
            Map.entry("javascript moderno", "Linguagem de programação e estrutura de código"),
            Map.entry("react componentes e hooks", "Linguagem de programação e estrutura de código"),
            Map.entry("typescript tipos e generics", "Linguagem de programação e estrutura de código"),
            Map.entry("complexidade e big o", "Estrutura de Dados"),
            Map.entry("estruturas de dados essenciais", "Estrutura de Dados"),
            Map.entry("escalabilidade horizontal e balanceamento", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("replicacao sharding e consistencia", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("cap pacelc e trade offs", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("mensageria e event driven", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("retry timeout e circuit breaker", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("idempotencia e exactly once", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("monolitos microsservicos e modularidade", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("cache cdn e filas", "Arquitetura de software e sistemas distribuídos"),
            Map.entry("llms tokens e embeddings", "Arquitetura"),
            Map.entry("prompt engineering e grounding", "Arquitetura"),
            Map.entry("rag chunking e vector store", "Arquitetura"),
            Map.entry("avaliacao e alucinacoes", "Arquitetura"),
            Map.entry("arquitetura de aplicacoes com llm", "Arquitetura"),
            Map.entry("fine tuning vs rag vs prompts", "Arquitetura")
    );

    private CuratedTopicAlias() {
    }

    static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9]+", " ")
                .trim().toLowerCase(Locale.ROOT);
    }

    /** Retorna a chave curada canonica; se o nome ja for uma chave, retorna o proprio nome. */
    static String resolve(String topicName) {
        if (topicName == null || topicName.isBlank()) return null;
        String key = normalize(topicName);
        String alias = BY_NORMALIZED_NODE.get(key);
        return alias != null ? alias : topicName.trim();
    }
}
