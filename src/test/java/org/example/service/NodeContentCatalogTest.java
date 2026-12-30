package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integridade do catalogo versionado dos 40 nos TOPIC (Etapa M2), sem dependencia de banco.
 */
class NodeContentCatalogTest {

    private static final Map<String, List<String>> EXPECTED_TITLES = Map.of(
            "backend", List.of(
                    "HTTP, DNS e redes", "Git e fluxo de trabalho", "Java moderno e orientacao a objetos",
                    "SQL e modelagem relacional", "Spring Data JPA e transacoes", "Cache e NoSQL",
                    "REST, OpenAPI e validacao", "Autenticacao e autorizacao",
                    "Testes automatizados", "Docker e CI/CD"),
            "frontend", List.of(
                    "HTML semantico e acessibilidade", "CSS moderno e layout responsivo", "JavaScript moderno",
                    "React: componentes e hooks", "TypeScript: tipos e generics", "Estado e data fetching",
                    "Testes de frontend", "Build, performance e deploy"),
            "fundamentos", List.of(
                    "Processos, threads e memoria", "Concorrencia e paralelismo", "TCP/IP, HTTP e TLS",
                    "DNS e roteamento", "Complexidade e Big-O", "Estruturas de dados essenciais",
                    "Git e colaboracao avancada"),
            "system-design", List.of(
                    "Escalabilidade horizontal e balanceamento", "Replicacao, sharding e consistencia",
                    "CAP, PACELC e trade-offs", "Mensageria e event-driven",
                    "Retry, timeout e circuit breaker", "Idempotencia e exactly-once",
                    "Monolitos, microsservicos e modularidade", "Cache, CDN e filas"),
            "engenharia-software-ia", List.of(
                    "LLMs, tokens e embeddings", "Prompt engineering e grounding",
                    "RAG: chunking e vector store", "Avaliacao e alucinacoes",
                    "Arquitetura de aplicacoes com LLM", "Seguranca, privacidade e custos",
                    "Fine-tuning vs RAG vs prompts"));

    private record Pack(String title, String docsUrl, Map<String, String> sections,
                        List<NodeContentCatalogService.QuestionSpec> questions,
                        List<NodeContentCatalogService.FlashcardSpec> flashcards,
                        List<NodeContentCatalogService.ExerciseSpec> exercises) {}

    private List<Pack> load() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        List<Pack> result = new ArrayList<>();
        Resource[] resources = new PathMatchingResourcePatternResolver(
                NodeContentCatalogTest.class.getClassLoader()).getResources("classpath*:content/nodes/*.json");
        assertTrue(resources.length > 0, "Nenhum recurso de catalogo encontrado");
        for (Resource resource : resources) {
            try (InputStream in = resource.getInputStream()) {
                JsonNode root = mapper.readTree(in);
                assertTrue(root.isArray(), "Catalogo deve ser array: " + resource.getFilename());
                for (JsonNode n : root) {
                    Map<String, String> sections = new LinkedHashMap<>();
                    n.get("sections").fields().forEachRemaining(e -> sections.put(e.getKey(), e.getValue().asText()));
                    List<NodeContentCatalogService.QuestionSpec> qs = new ArrayList<>();
                    for (JsonNode q : n.get("questions")) {
                        List<String> options = new ArrayList<>();
                        q.get("options").forEach(o -> options.add(o.asText()));
                        qs.add(new NodeContentCatalogService.QuestionSpec(text(q, "text"), List.copyOf(options),
                                q.path("correctIndex").asInt(-1), text(q, "explanation"),
                                text(q, "difficulty"), text(q, "category")));
                    }
                    List<NodeContentCatalogService.FlashcardSpec> fs = new ArrayList<>();
                    for (JsonNode f : n.get("flashcards")) {
                        fs.add(new NodeContentCatalogService.FlashcardSpec(text(f, "front"), text(f, "back"),
                                text(f, "difficulty"), text(f, "category")));
                    }
                    List<NodeContentCatalogService.ExerciseSpec> es = new ArrayList<>();
                    for (JsonNode e : n.get("exercises")) {
                        es.add(new NodeContentCatalogService.ExerciseSpec(text(e, "title"), text(e, "description"),
                                text(e, "starterCode"), text(e, "solution"),
                                text(e, "difficulty"), text(e, "category")));
                    }
                    result.add(new Pack(text(n, "title"), text(n, "docsUrl"), Map.copyOf(sections),
                            List.copyOf(qs), List.copyOf(fs), List.copyOf(es)));
                }
            }
        }
        return result;
    }

    private static String text(JsonNode n, String field) {
        return n == null || !n.has(field) || n.get(field).isNull() ? null : n.get(field).asText();
    }

    @Test
    @Disabled("Apenas roda quando todos os 5 lotes M2 estiverem carregados (backend + fundamentos/frontend/system-design/engenharia-software-ia)")
    void catalog_coversExactlyThe40TopicNodesOfTheFiveRoadmaps() throws Exception {
        List<Pack> packs = load();
        Map<String, List<String>> actual = new TreeMap<>();
        for (Pack p : packs) {
            for (Map.Entry<String, List<String>> entry : EXPECTED_TITLES.entrySet()) {
                if (entry.getValue().contains(p.title())) {
                    actual.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(p.title());
                }
            }
        }
        assertEquals(40, packs.size(), "Catalogo deve conter exatamente 40 pacotes");
        assertEquals(EXPECTED_TITLES.keySet(), actual.keySet());
        for (Map.Entry<String, List<String>> entry : EXPECTED_TITLES.entrySet()) {
            assertEquals(entry.getValue().size(), actual.get(entry.getKey()).size(), "trilha " + entry.getKey());
            assertTrue(actual.get(entry.getKey()).containsAll(entry.getValue()));
        }
    }

    @Test
    void catalog_passesTheRealNodeContentGateWithoutMacroOrCrossCollisions() throws Exception {
        List<Pack> packs = load();
        Set<String> seen = new HashSet<>();
        for (Pack p : packs) {
            assertTrue(seen.add(ContentReadiness.normalize(p.title())), "Titulo duplicado: " + p.title());
            assertFalse(MacroSeedSignatures.matchesText(p.title()));
            assertTrue(p.docsUrl() != null && p.docsUrl().startsWith("https://"), "docsUrl: " + p.title());
            assertEquals(Set.copyOf(ContentCoverageService.CCS_SECTIONS), p.sections().keySet(),
                    "Secoes CCS exatas: " + p.title());
            for (String section : ContentCoverageService.CCS_SECTIONS) {
                String clean = ContentReadiness.sectionBodies(NodeContentCatalogService.buildSummaryContent(toNodePack(p)))
                        .get(section).replaceAll("(?s)<!--.*?-->", "").replaceAll("(?m)^\\s*#+\\s+.*$", "")
                        .replaceAll("\\s+", " ").trim();
                assertTrue(clean.length() >= ContentReadiness.MIN_SECTION_CHARS,
                        p.title() + "/" + section + " com " + clean.length() + " chars");
            }
            assertTrue(ContentReadiness.isRealSummaryContent(
                            NodeContentCatalogService.buildSummaryContent(toNodePack(p))),
                    "Resumo nao passa no gate: " + p.title());

            assertTrue(p.questions().size() >= 8, "Questoes <8: " + p.title());
            assertTrue(p.flashcards().size() >= 5, "Flashcards <5: " + p.title());
            assertTrue(p.exercises().size() >= 2, "Exercicios <2: " + p.title());

            List<String> correctNormalized = new ArrayList<>();
            Set<String> localKeys = new HashSet<>();
            for (var q : p.questions()) {
                assertUnique(seen, localKeys, q.text(), "question:" + p.title());
                assertFalse(MacroSeedSignatures.matchesText(q.text()), "Colisao macro: " + q.text());
                assertEquals(4, q.options().size(), "4 opcoes: " + q.text());
                assertEquals(0, q.correctIndex(), "Resposta correta deve ser a primeira: " + q.text());
                Set<String> normalizedOptions = new HashSet<>();
                for (String option : q.options()) {
                    assertTrue(option != null && !option.isBlank() && option.length() <= 500);
                    assertTrue(normalizedOptions.add(ContentReadiness.normalize(option)),
                            "Opcoes duplicadas: " + q.text());
                }
                assertTrue(q.explanation() != null && q.explanation().length() >= 40,
                        "Explicacao curta: " + q.text());
                correctNormalized.add(ContentReadiness.normalize(q.options().get(0)));
            }
            for (var q : p.questions()) {
                for (int i = 1; i < 4; i++) {
                    assertFalse(correctNormalized.contains(ContentReadiness.normalize(q.options().get(i))),
                            "Distrator e resposta correta de outra questao: " + q.options().get(i));
                }
            }
            for (var f : p.flashcards()) {
                assertUnique(seen, localKeys, f.front(), "flashcard:" + p.title());
                assertFalse(MacroSeedSignatures.matchesText(f.front()), "Colisao macro: " + f.front());
                assertTrue(f.back() != null && f.back().length() >= 25, "Verso curto: " + f.front());
            }
            for (var e : p.exercises()) {
                assertUnique(seen, localKeys, e.title(), "exercise:" + p.title());
                assertFalse(MacroSeedSignatures.matchesText(e.title()), "Colisao macro: " + e.title());
                assertTrue(e.description() != null && e.description().length() >= 50);
                assertTrue(e.starterCode() != null && !e.starterCode().isBlank());
                assertTrue(e.solution() != null && !e.solution().isBlank());
            }
        }
    }

    private static void assertUnique(Set<String> global, Set<String> local, String value, String kind) {
        String key = ContentReadiness.normalize(value);
        assertTrue(key != null && !key.isEmpty());
        assertTrue(global.add(key), "Colisao cruzada (" + kind + "): " + value);
        assertTrue(local.add(key), "Duplicata interna (" + kind + "): " + value);
    }

    private static NodeContentCatalogService.NodePack toNodePack(Pack p) {
        return new NodeContentCatalogService.NodePack(p.title(), p.docsUrl(), p.sections(),
                p.questions(), p.flashcards(), p.exercises());
    }
}
