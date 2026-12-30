package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Criterio unico de conteudo real e especifico do no (Etapas L1 + M1).
 *
 * <p>Um no so esta pronto para conclusao quando possui resumo CCS substancial e
 * nao generico/esqueleto/macro, itens (questoes/flashcards/exercicios) reais e
 * especificos do seu proprio topico (sem assinatura de seed macro e sem tag
 * {@code generico}), e docsUrl informado. Contagem bruta e prontidao real sao
 * separadas: itens {@code seed/generico} e macro continuam no banco, mas nao
 * validam o no.</p>
 */
public final class ContentReadiness {

    public static final String STATUS_READY = "READY";
    public static final String STATUS_GENERIC = "GENERIC";
    public static final String STATUS_EMPTY = "EMPTY";
    public static final String TAG_GENERIC = "generico";
    /** Proveniencia positiva do catalogo versionado de nos (Etapa M2). */
    public static final String TAG_NODE_PACK = "node-pack";
    /** Piso de substancia por secao CCS do resumo principal do no. */
    public static final int MIN_SECTION_CHARS = 200;
    public static final int MIN_TOTAL_CHARS = 2500;
    public static final String CATALOG_MARKER = "<!-- node-pack:v1 -->";

    /** Frases fixas do esqueleto gerado por RoadmapSeedService.buildSummaryContent. */
    private static final List<String> SKELETON_PHRASES = List.of(
            "o que e e por que importa",
            "termos e mecanismos principais",
            "quando usar e quando evitar",
            "aprofunde lendo a documentacao oficial e experimentando um exemplo pequeno",
            "reproduza o conceito em um projeto pequeno",
            "altere parametros e observe o resultado",
            "comece simples e evolua",
            "meca antes de otimizar",
            "documente decisoes",
            "ignorar requisitos e copiar solucoes",
            "otimizar cedo demais",
            "nao testar cenarios de falha",
            "consigo explicar o conceito com minhas palavras",
            "sei implementar um exemplo minimo",
            "conheco os principais trade offs",
            "documentacao oficial nao informada"
    );

    private ContentReadiness() {
    }

    public static boolean isRealSummary(Summary summary) {
        if (summary == null) return false;
        try {
            return isRealSummaryContent(summary.getContent());
        } catch (Exception e) {
            // proxy LazyInitializationException (entidade detached) ou conteudo inacessivel
            return false;
        }
    }

    public static boolean isRealSummaryContent(String content) {
        if (!ContentCoverageService.isComplete(content)) return false;
        if (ContentTemplateProvider.hasGenericCcsSections(content)) return false;
        if (isSkeletonSummary(content)) return false;
        Map<String, String> bodies = sectionBodies(content);
        if (bodies.size() != ContentCoverageService.CCS_SECTIONS.size()) return false;
        int total = 0;
        for (Map.Entry<String, String> entry : bodies.entrySet()) {
            String body = cleanBody(entry.getValue());
            if (body.length() < MIN_SECTION_CHARS) return false;
            if (ContentTemplateProvider.isMacroCuratedSection(entry.getKey(), body)) return false;
            total += body.length();
        }
        return total >= MIN_TOTAL_CHARS;
    }

    /** Reconhece o esqueleto fixo de 8 cabecalhos de RoadmapSeedService.buildSummaryContent. */
    public static boolean isSkeletonSummary(String content) {
        if (content == null || content.isBlank()) return true;
        String normalized = normalize(content);
        int hits = 0;
        for (String phrase : SKELETON_PHRASES) {
            if (normalized.contains(normalize(phrase))) hits++;
        }
        return hits >= 4;
    }

    /** Reconhece resumos gravados pelo proprio catalogo versionado de nos. */
    public static boolean isCatalogSummary(String content) {
        return content != null && content.contains(CATALOG_MARKER);
    }

    public static boolean isRealQuestion(Question q) {
        return q != null && !hasGenericTag(q.getTags()) && notBlank(q.getText());
    }

    public static boolean isRealFlashcard(Flashcard f) {
        return f != null && !hasGenericTag(f.getTags()) && notBlank(f.getFront());
    }

    public static boolean isRealExercise(Exercise e) {
        return e != null && !hasGenericTag(e.getTags()) && notBlank(e.getTitle());
    }

    /** Item real e especifico do topico do no: nao generico, nao macro, vinculado ao topicId. */
    public static boolean isRealNodeQuestion(Question q, Long topicId) {
        return topicId != null && isRealQuestion(q)
                && belongsToTopic(q.getTopic(), topicId)
                && !MacroSeedSignatures.matchesQuestion(q);
    }

    public static boolean isRealNodeFlashcard(Flashcard f, Long topicId) {
        return topicId != null && isRealFlashcard(f)
                && belongsToTopic(f.getTopic(), topicId)
                && !MacroSeedSignatures.matchesFlashcard(f);
    }

    public static boolean isRealNodeExercise(Exercise e, Long topicId) {
        return topicId != null && isRealExercise(e)
                && belongsToTopic(e.getTopic(), topicId)
                && !MacroSeedSignatures.matchesExercise(e);
    }

    private static boolean belongsToTopic(org.example.entity.Topic topic, Long topicId) {
        if (topic == null) return false;
        try {
            return topicId.equals(topic.getId());
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasGenericTag(List<String> tags) {
        if (tags == null) return false;
        for (String tag : tags) {
            if (tag != null && (TAG_GENERIC.equalsIgnoreCase(tag.trim())
                    || tag.trim().toLowerCase(java.util.Locale.ROOT).contains("generico"))) {
                return true;
            }
        }
        return false;
    }

    /** Classifica um no a partir de suas contagens reais e lacunas de conteudo. */
    public static String status(boolean summaryReal, long realQuestions, long realFlashcards,
                                long realExercises, boolean hasDocsUrl, List<String> missing) {
        if (missing == null || missing.isEmpty()) return STATUS_READY;
        boolean hasAnyReal = summaryReal || realQuestions > 0 || realFlashcards > 0 || realExercises > 0;
        return hasAnyReal ? STATUS_GENERIC : STATUS_EMPTY;
    }

    public static List<String> missing(boolean summaryReal, long realQuestions, long realFlashcards,
                                       long realExercises, boolean hasDocsUrl,
                                       int minQuestions, int minFlashcards, int minExercises) {
        List<String> missing = new ArrayList<>();
        if (!summaryReal) missing.add("resumo CCS real");
        if (realQuestions < minQuestions) missing.add("questoes reais<" + minQuestions);
        if (realFlashcards < minFlashcards) missing.add("flashcards reais<" + minFlashcards);
        if (realExercises < minExercises) missing.add("exercicios reais<" + minExercises);
        if (!hasDocsUrl) missing.add("docsUrl");
        return missing;
    }

    /** Normalizacao deterministica usada por assinaturas, titulos e comparacoes de conteudo. */
    public static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9]+", " ")
                .trim().toLowerCase(Locale.ROOT);
    }

    /** Mapa de corpo por cabecalho "## " canonico ( somente os 8 esperados, sem extras ). */
    public static Map<String, String> sectionBodies(String content) {
        Map<String, String> bodies = new java.util.LinkedHashMap<>();
        if (content == null) return bodies;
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
        Map<String, String> canonical = new java.util.LinkedHashMap<>();
        for (String section : ContentCoverageService.CCS_SECTIONS) {
            for (Map.Entry<String, String> entry : bodies.entrySet()) {
                String h = ContentTemplateProvider.normalizeKey(entry.getKey());
                String target = ContentTemplateProvider.normalizeKey(section);
                if (h.equals(target) || h.startsWith(target + " ")
                        || h.startsWith(target + ":") || h.startsWith(target + "/")
                        || h.startsWith(target + " -")) {
                    canonical.put(section, entry.getValue());
                    break;
                }
            }
        }
        // Cabecalhos "## " fora dos 8 canonicos invalidam o resumo principal do no.
        if (canonical.size() != bodies.size()) return Map.of();
        return canonical;
    }

    private static String cleanBody(String body) {
        return body.replaceAll("(?s)<!--.*?-->", "")
                .replaceAll("(?m)^\\s*#+\\s+.*$", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
