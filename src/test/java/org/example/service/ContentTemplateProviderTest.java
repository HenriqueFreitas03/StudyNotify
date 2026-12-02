package org.example.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentTemplateProviderTest {

    private final ContentTemplateProvider provider = new ContentTemplateProvider();

    @Test
    void curatedTopic_returnsSpecificContent() {
        assertTrue(provider.hasCuratedContent("Java"));
        assertTrue(provider.hasCuratedContent("Autenticação, autorização e segurança"));

        String texto = provider.sectionText("Java", "Visao geral");
        assertTrue(texto.contains("JVM"));
        assertFalse(texto.contains("Visao geral do tema"));
    }

    @Test
    void allCcsSections_haveCuratedContentForKnownTopics() {
        for (String section : provider.sections()) {
            String texto = provider.sectionText("Spring Boot", section);
            assertFalse(texto.isBlank(), "secao vazia: " + section);
        }
    }

    @Test
    void unknownTopic_fallsBackToGenericTemplate() {
        String texto = provider.sectionText("Topico inexistente", "Visao geral");
        assertTrue(texto.contains("Topico inexistente"));
        assertTrue(texto.contains("conceitos fundamentais"));
    }
}
