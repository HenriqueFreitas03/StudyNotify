package org.example.service;

import org.example.entity.Summary;
import org.example.repository.SummaryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    @Mock
    private SummaryRepository repository;
    @Mock
    private TopicService topicService;
    @Mock
    private org.example.repository.RoadmapNodeRepository roadmapNodeRepository;

    @InjectMocks
    private SummaryService service;

    @Test
    void updateStatus_normalizesValue() {
        Summary s = new Summary();
        s.setId(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(s));
        when(repository.save(any(Summary.class))).thenReturn(s);

        Summary updated = service.updateStatus(3L, "summarized");

        assertEquals("SUMMARIZED", updated.getProcessingStatus());
    }

    @Test
    void upsertByUrl_reusesExistingSummaryAndSetsStatus() {
        Summary existing = new Summary();
        existing.setId(9L);
        when(repository.findByTopicIdAndSourceUrl(1L, "https://docs.spring.io"))
                .thenReturn(List.of(existing));
        when(repository.save(any(Summary.class))).thenReturn(existing);

        Summary result = service.upsertByUrl("Novo titulo", "Conteudo", 1L,
                "https://docs.spring.io", "INGESTED");

        assertEquals(9L, result.getId());
        assertEquals("Novo titulo", result.getTitle());
        assertEquals("INGESTED", result.getProcessingStatus());
        verify(repository).save(existing);
    }

    @Test
    void findByStatus_delegatesToRepository() {
        when(repository.findByProcessingStatusIgnoreCase("REVIEWED")).thenReturn(List.of());
        assertEquals(0, service.findByStatus("REVIEWED").size());
    }
}

