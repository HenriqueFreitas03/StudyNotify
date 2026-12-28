package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;

import java.util.ArrayList;
import java.util.List;

/**
 * Criterio unico de conteudo real (Etapa L1).
 *
 * <p>Um no so esta pronto para conclusao quando possui resumo CCS com seções
 * preenchidas e nao genericas, itens (questoes/flashcards/exercicios) sem tag
 * {@code generico} e docsUrl informado. Contagem bruta e prontidao real sao
 * separadas: itens {@code seed/generico} continuam no banco, mas nao validam o no.</p>
 */
public final class ContentReadiness {

    public static final String STATUS_READY = "READY";
    public static final String STATUS_GENERIC = "GENERIC";
    public static final String STATUS_EMPTY = "EMPTY";
    public static final String TAG_GENERIC = "generico";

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
        return ContentCoverageService.isComplete(content)
                && !ContentTemplateProvider.hasGenericCcsSections(content);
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
        boolean hasAnyReal = summaryReal || realQuestions > 0 || realFlashcards > 0 || realExercises > 0 || hasDocsUrl;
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

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
