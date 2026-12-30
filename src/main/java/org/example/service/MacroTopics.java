package org.example.service;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Os 12 topicos macro canonicos semeados por {@link TopicService#seed()}.
 *
 * <p>Etapa M1: apenas estes nomes podem receber seeds de catalogo macro
 * ({@link CuratedContentSeedService}, {@link StudyContentSeedService},
 * {@link ComprehensiveContentSeedService}) e enriquecimento CCS generico.
 * Titulos especificos dos nos do roadmap ficam fora deste conjunto.</p>
 */
public final class MacroTopics {

    public static final Set<String> NAMES = Set.copyOf(new LinkedHashSet<>(java.util.List.of(
            "Java",
            "Spring Boot",
            "Estrutura de Dados",
            "Arquitetura",
            "Fundamentos de computação, redes e internet",
            "Linguagem de programação e estrutura de código",
            "Bancos de dados e armazenamento",
            "Construção de APIs e comunicação entre serviços",
            "Autenticação, autorização e segurança",
            "Testes automatizados",
            "Arquitetura de software e sistemas distribuídos",
            "DevOps, nuvem e observabilidade"
    )));

    private MacroTopics() {
    }

    public static boolean isMacroName(String name) {
        return exactMacroName(name) != null;
    }

    /** Retorna o nome canonico macro quando {@code name} casa (ignorando acentos/caixa); caso contrario, null. */
    public static String exactMacroName(String name) {
        if (name == null || name.isBlank()) return null;
        String key = ContentReadiness.normalize(name);
        for (String macro : NAMES) {
            if (ContentReadiness.normalize(macro).equals(key)) return macro;
        }
        return null;
    }

    static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9]+", " ")
                .trim().toLowerCase(Locale.ROOT);
    }
}
