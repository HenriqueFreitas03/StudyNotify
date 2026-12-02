package org.example.service;

import org.example.entity.Summary;
import org.example.entity.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentEnrichmentServiceTest {

    @Mock
    private SummaryService summaryService;
    @Mock
    private ContentTemplateProvider templateProvider;

    private ContentEnrichmentService service;

    @BeforeEach
    void setUp() {
        service = new ContentEnrichmentService(summaryService, templateProvider);
    }

    private Summary summary(String content) {
        Summary s = new Summary();
        s.setId(1L);
        s.setTitle("Teste");
        Topic t = new Topic();
        t.setId(10L);
        t.setName("Java");
        s.setTopic(t);
        s.setContent(content);
        return s;
    }

    private void stubUpdate() {
        when(summaryService.update(anyLong(), any(), anyString(), any(), any())).thenAnswer(inv -> {
            Summary updated = new Summary();
            updated.setId(inv.getArgument(0));
            updated.setContent(inv.getArgument(2));
            return updated;
        });
    }

    @Test
    void enrichAppendsMissingSectionsAndMarker() {
        Summary s = summary("Conteudo curto");
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(s);
        stubUpdate();

        Summary result = service.enrichSummary(1L, false);
        String content = result.getContent();
        assertTrue(content.contains("## Visao geral"));
        assertTrue(content.contains("## Referencias"));
        assertTrue(content.contains(ContentEnrichmentService.MARKER));
        assertEquals(8, ContentCoverageService.countSections(content));
    }

    @Test
    void enrichIsIdempotentWhenAlreadyComplete() {
        String complete = "## Visao geral\n\ntexto\n\n## Conceitos-chave\n\nx\n\n## Funcionamento interno\n\nx\n\n"
                + "## Exemplo pratico\n\nx\n\n## Boas praticas\n\nx\n\n## Erros comuns\n\nx\n\n"
                + "## Pontos-chave de revisao\n\nx\n\n## Referencias\n\nx\n\n" + ContentEnrichmentService.MARKER + "\n";
        Summary s = summary(complete);
        when(summaryService.findById(1L)).thenReturn(s);
        Summary result = service.enrichSummary(1L, false);
        verify(summaryService, never()).update(anyLong(), any(), anyString(), any(), any());
        assertTrue(result.getContent().contains(ContentEnrichmentService.MARKER));
    }

    @Test
    void enrichAllProcessesAllSummaries() {
        Summary s1 = summary("curto");
        Summary s2 = summary("curto2");
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findAll()).thenReturn(List.of(s1, s2));
        when(summaryService.findById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            Summary s = new Summary();
            s.setId(id);
            s.setTitle("T");
            s.setContent("curto");
            Topic t = new Topic();
            t.setName("Java");
            s.setTopic(t);
            return s;
        });
        stubUpdate();
        int count = service.enrichAll();
        assertEquals(2, count);
    }

    @Test
    void enrichForceRemovesOldMarkerAndAppendsOnce() {
        String old = "curto " + ContentEnrichmentService.MARKER;
        Summary s = summary(old);
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(s);
        stubUpdate();
        Summary result = service.enrichSummary(1L, true);
        String content = result.getContent();
        assertEquals(1, content.split(ContentEnrichmentService.MARKER, -1).length - 1);
    }

    @Test
    void enrichForceTwiceDoesNotDuplicateSectionsOrLink() {
        String[] holder = {"curto"};
        when(summaryService.findById(1L)).thenAnswer(inv -> summary(holder[0]));
        when(summaryService.existsByTopicIdAndTitle(10L, "Conteudo Abrangente - Java")).thenReturn(true);
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.update(anyLong(), any(), anyString(), any(), any())).thenAnswer(inv -> {
            holder[0] = inv.getArgument(2);
            Summary u = new Summary();
            u.setId(1L);
            u.setContent(holder[0]);
            return u;
        });

        service.enrichSummary(1L, true);
        Summary result = service.enrichSummary(1L, true);
        String content = result.getContent();
        assertEquals(8, ContentCoverageService.countSections(content));
        assertEquals(1, content.split("Versao completa em", -1).length - 1);
        assertEquals(1, content.split(ContentEnrichmentService.MARKER, -1).length - 1);
    }

    @Test
    void enrichUsesHeaderAwarenessWhenSectionNamesAppearInline() {
        // Os nomes das secoes aparecem no texto, mas sem cabecalhos "## ".
        String inline = "Visao geral, conceitos-chave, funcionamento interno, exemplo pratico, boas praticas, "
                + "erros comuns, pontos-chave de revisao e referencias.";
        Summary s = summary(inline);
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(s);
        stubUpdate();

        Summary result = service.enrichSummary(1L, false);
        assertEquals(8, ContentCoverageService.countSections(result.getContent()));
        assertTrue(ContentCoverageService.isComplete(result.getContent()));
    }

    @Test
    void enrichKeepsShortSummaryAsSubSummaryWithComprehensiveLink() {
        Summary shortSummary = summary("Conteudo curto");

        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(shortSummary);
        when(summaryService.existsByTopicIdAndTitle(10L, "Conteudo Abrangente - Java")).thenReturn(true);
        stubUpdate();

        Summary result = service.enrichSummary(1L, false);
        String content = result.getContent();
        assertTrue(content.contains("Sub-resumo de"));
        assertTrue(content.contains("Versao completa em \"Conteudo Abrangente - Java\""));
        assertTrue(content.startsWith("Conteudo curto"));
    }

    @Test
    void enrichCompleteWithoutMarkerAddsLinkAndMarker() {
        String complete = "## Visao geral\n\nx\n\n## Conceitos-chave\n\nx\n\n## Funcionamento interno\n\nx\n\n"
                + "## Exemplo pratico\n\nx\n\n## Boas praticas\n\nx\n\n## Erros comuns\n\nx\n\n"
                + "## Pontos-chave de revisao\n\nx\n\n## Referencias\n\nx";
        Summary s = summary(complete);
        when(summaryService.findById(1L)).thenReturn(s);
        when(summaryService.existsByTopicIdAndTitle(10L, "Conteudo Abrangente - Java")).thenReturn(true);
        stubUpdate();

        Summary result = service.enrichSummary(1L, false);
        String content = result.getContent();
        assertTrue(content.contains(ContentEnrichmentService.MARKER));
        assertTrue(content.contains("Sub-resumo de"));
        assertEquals(1, content.split("Versao completa em", -1).length - 1);
        assertTrue(ContentCoverageService.missingSectionHeaders(content).isEmpty());
    }

    @Test
    void enrichUsesCuratedTopicContentWhenAvailable() {
        ContentEnrichmentService curated = new ContentEnrichmentService(summaryService, new ContentTemplateProvider());
        Summary s = summary("Conteudo curto");
        when(summaryService.findById(1L)).thenReturn(s);
        stubUpdate();

        Summary result = curated.enrichSummary(1L, false);
        String content = result.getContent();
        assertTrue(content.contains("## Visao geral"));
        assertTrue(content.contains("JVM"));
        assertFalse(content.contains("Visao geral do tema Java: conceitos fundamentais"));
    }
}
