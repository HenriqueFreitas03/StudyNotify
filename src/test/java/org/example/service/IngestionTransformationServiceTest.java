package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Summary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionTransformationServiceTest {

    private static final String CONTENT =
            "Java records provide immutable data carriers with generated equals hashCode and toString methods.";

    @Mock
    private SummaryService summaryService;
    @Mock
    private FlashcardService flashcardService;

    @org.mockito.InjectMocks
    private IngestionTransformationService service;

    private Summary summary(long id, String status) {
        Summary s = new Summary();
        s.setId(id);
        s.setTitle("Fonte oficial");
        s.setProcessingStatus(status);
        return s;
    }

    @Test
    void transform_upsertsByUrlAndMarksSummarized() {
        when(summaryService.upsertByUrl(anyString(), anyString(), nullable(Long.class), anyString(), eq("INGESTED")))
                .thenReturn(summary(5L, "INGESTED"));
        when(flashcardService.findAll(nullable(Long.class))).thenReturn(List.of());
        when(summaryService.updateStatus(5L, "SUMMARIZED")).thenReturn(summary(5L, "SUMMARIZED"));

        var result = service.transform("Fonte oficial", CONTENT, 1L, "https://docs.oracle.com/java");

        assertEquals(5L, result.summaryId());
        assertEquals("SUMMARIZED", result.status());
        assertEquals(1, result.flashcardsCreated());
        verify(flashcardService, times(1)).create(anyString(), anyString(), eq("MEDIUM"), anyList(), eq(1L));
    }

    @Test
    void transform_isIdempotentForExistingFlashcards() {
        Flashcard existing = new Flashcard();
        existing.setFront("Complete: Java records provide immutable data carriers with generated ...");
        when(summaryService.upsertByUrl(anyString(), anyString(), nullable(Long.class), anyString(), eq("INGESTED")))
                .thenReturn(summary(5L, "INGESTED"));
        when(flashcardService.findAll(nullable(Long.class))).thenReturn(List.of(existing));
        when(summaryService.updateStatus(5L, "SUMMARIZED")).thenReturn(summary(5L, "SUMMARIZED"));

        var result = service.transform("Fonte oficial", CONTENT, 1L, "https://docs.oracle.com/java");

        assertEquals(0, result.flashcardsCreated());
        verify(flashcardService, never()).create(anyString(), anyString(), anyString(), anyList(), nullable(Long.class));
    }

    @Test
    void review_marksSummaryAsReviewed() {
        when(summaryService.updateStatus(7L, "REVIEWED")).thenReturn(summary(7L, "REVIEWED"));
        assertEquals("REVIEWED", service.review(7L).getProcessingStatus());
    }

    @Test
    void transform_rejectsBlankContent() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.transform("Titulo", " ", 1L, "https://docs.oracle.com/java"));
    }
}
