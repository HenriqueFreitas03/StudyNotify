package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Assinaturas deterministicas do conteudo plantado pelos seeds macro.
 *
 * <p>Fonte unica usada pelo gate de conteudo real do no (M1), pela reconciacao
 * nao destrutiva (M3) e pelos testes do catalogo (M2). Nao depende de LLM nem de rede.</p>
 */
public final class MacroSeedSignatures {

    private static final String RESOURCE = "/content/macro-signatures.txt";

    private static final Set<String> SIGNATURES = loadSignatures();
    private static final Map<String, String> SOURCE_BY_SIGNATURE = buildSources();

    private MacroSeedSignatures() {
    }

    public static boolean matchesText(String text) {
        if (text == null) return false;
        return SIGNATURES.contains(ContentReadiness.normalize(text));
    }

    public static boolean matchesQuestion(Question question) {
        return question != null && matchesText(question.getText());
    }

    public static boolean matchesFlashcard(Flashcard flashcard) {
        return flashcard != null && matchesText(flashcard.getFront());
    }

    public static boolean matchesExercise(Exercise exercise) {
        return exercise != null && matchesText(exercise.getTitle());
    }

    /** Macro de origem (nome canonico) de uma assinatura plantada por FACTS/DRILLS, ou null. */
    public static String macroSourceOf(String text) {
        if (text == null) return null;
        return SOURCE_BY_SIGNATURE.get(ContentReadiness.normalize(text));
    }

    /** Prefixos de resumos auxiliares gerados pelo seed macro (nao apagados em M). */
    public static boolean isAuxiliarySummaryTitle(String title) {
        if (title == null) return false;
        String t = title.trim();
        return t.startsWith("Guia de estudo - ")
                || t.startsWith("Exemplos praticos - ")
                || t.startsWith("Referencias e aprofundamento - ")
                || t.startsWith("Checklist de leitura - ")
                || t.startsWith("Conteudo Abrangente - ");
    }

    public static int signatureCount() {
        return SIGNATURES.size();
    }

    private static Set<String> loadSignatures() {
        java.util.Set<String> result = new java.util.HashSet<>();
        try (InputStream in = MacroSeedSignatures.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Recurso de assinaturas macro ausente: " + RESOURCE);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    result.add(ContentReadiness.normalize(trimmed));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler assinaturas macro", e);
        }
        // FACTS/DRILLS tambem sao adicionados diretamente para manter sincronia com o codigo-fonte.
        CuratedContentSeedService.facts().forEach((macro, facts) -> {
            for (String[] fact : facts) {
                result.add(ContentReadiness.normalize(fact[1]));
                result.add(ContentReadiness.normalize(fact[2]));
            }
        });
        CuratedContentSeedService.drills().forEach((macro, drills) -> {
            for (String[] drill : drills) {
                result.add(ContentReadiness.normalize(drill[0]));
            }
        });
        result.remove("");
        return Set.copyOf(result);
    }

    private static Map<String, String> buildSources() {
        Map<String, String> map = new HashMap<>();
        CuratedContentSeedService.facts().forEach((macro, facts) -> {
            for (String[] fact : facts) {
                map.put(ContentReadiness.normalize(fact[1]), macro);
                map.put(ContentReadiness.normalize(fact[2]), macro);
            }
        });
        CuratedContentSeedService.drills().forEach((macro, drills) -> {
            for (String[] drill : drills) {
                map.put(ContentReadiness.normalize(drill[0]), macro);
            }
        });
        return Map.copyOf(map);
    }
}
