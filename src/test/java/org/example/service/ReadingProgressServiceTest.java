package org.example.service;

import org.example.entity.ReadingProgress;
import org.example.entity.Summary;
import org.example.repository.ReadingProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingProgressServiceTest {

    @Mock
    private ReadingProgressRepository repository;
    @Mock
    private SummaryService summaryService;

    private ReadingProgressService service;
    private Summary summary;

    @BeforeEach
    void setUp() {
        service = new ReadingProgressService(repository, summaryService);
        ReflectionTestUtils.setField(service, "charsPerPage", 4000);
        summary = new Summary();
        summary.setId(10L);
        summary.setContent("x".repeat(9000));
        lenient().when(summaryService.findById(10L)).thenReturn(summary);
        lenient().when(repository.save(any(ReadingProgress.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void totalPages_usesCharsPerPage() {
        assertEquals(3, service.totalPages(summary.getContent()));
        assertEquals(1, service.totalPages(null));
    }

    @Test
    void page_clampsAndMarksReading() {
        when(repository.findBySummaryId(10L)).thenReturn(Optional.empty());
        ReadingProgress rp = service.page(10L, 2);
        assertEquals(2, rp.getCurrentPage());
        assertEquals(3, rp.getTotalPages());
        assertEquals(ReadingProgress.STATUS_READING, rp.getStatus());
    }

    @Test
    void page_beyondTotal_marksDone() {
        when(repository.findBySummaryId(10L)).thenReturn(Optional.empty());
        ReadingProgress rp = service.page(10L, 99);
        assertEquals(3, rp.getCurrentPage());
        assertEquals(ReadingProgress.STATUS_DONE, rp.getStatus());
    }

    @Test
    void progress_recalculatesTotalWhenContentGrows() {
        ReadingProgress existing = new ReadingProgress();
        existing.setSummaryId(10L);
        existing.setCurrentPage(2);
        existing.setTotalPages(1);
        existing.setStatus(ReadingProgress.STATUS_DONE);
        when(repository.findBySummaryId(10L)).thenReturn(Optional.of(existing));

        ReadingProgress rp = service.progress(10L);
        assertEquals(3, rp.getTotalPages());
        assertEquals(ReadingProgress.STATUS_READING, rp.getStatus());
    }

    @Test
    void complete_marksDoneAndTotal() {
        when(repository.findBySummaryId(10L)).thenReturn(Optional.empty());
        ReadingProgress rp = service.complete(10L);
        assertTrue(ReadingProgress.STATUS_DONE.equals(rp.getStatus()));
        assertEquals(3, rp.getCurrentPage());
    }

    @Test
    void currentPage_returnsZeroWhenMissing() {
        when(repository.findBySummaryId(anyLong())).thenReturn(Optional.empty());
        assertEquals(0, service.currentPage(10L));
    }
}
