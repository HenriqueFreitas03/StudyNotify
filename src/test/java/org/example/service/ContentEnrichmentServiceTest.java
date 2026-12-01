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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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
        t.setName("Java");
        s.setTopic(t);
        s.setContent(content);
        return s;
    }

    @Test
    void enrichAppendsMissingSectionsAndMarker() {
        Summary s = summary("Conteudo curto");
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(s);
        when(summaryService.update(anyLong(), any(), anyString(), any(), any())).thenAnswer(inv -> {
            Summary updated = new Summary();
            updated.setId(1L);
            updated.setContent(inv.getArgument(2));
            return updated;
        });

        Summary result = service.enrichSummary(1L, false);
        String content = result.getContent();
        assertTrue(content.contains("## Visao geral"));
        assertTrue(content.contains(ContentEnrichmentService.MARKER));
    }

    @Test
    void enrichIsIdempotent() {
        String complete = "## Visao geral\n\ntexto\n\n" + ContentEnrichmentService.MARKER + "\n";
        Summary s = summary(complete);
        when(summaryService.findById(1L)).thenReturn(s);
        Summary result = service.enrichSummary(1L, false);
        verify(summaryService, org.mockito.Mockito.never()).update(anyLong(), any(), anyString(), any(), any());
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
        when(summaryService.update(anyLong(), any(), anyString(), any(), any())).thenAnswer(inv -> {
            Summary u = new Summary();
            u.setId(inv.getArgument(0));
            u.setContent(inv.getArgument(2));
            return u;
        });
        int count = service.enrichAll();
        assertEquals(2, count);
    }

    @Test
    void enrichForceRemovesOldMarkerAndAppendsOnce() {
        String old = "curto " + ContentEnrichmentService.MARKER;
        Summary s = summary(old);
        when(templateProvider.sectionText(anyString(), anyString())).thenReturn("texto curado");
        when(summaryService.findById(1L)).thenReturn(s);
        when(summaryService.update(anyLong(), any(), anyString(), any(), any())).thenAnswer(inv -> {
            Summary u = new Summary();
            u.setId(1L);
            u.setContent(inv.getArgument(2));
            return u;
        });
        Summary result = service.enrichSummary(1L, true);
        String content = result.getContent();
        assertEquals(1, content.split(ContentEnrichmentService.MARKER, -1).length - 1);
    }
}