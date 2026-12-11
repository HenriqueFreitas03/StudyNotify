package org.example.service;

import org.example.entity.ReadingProgress;
import org.example.entity.Summary;
import org.example.repository.ReadingProgressRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Persiste o progresso de leitura de um resumo em paginas. O total de paginas e
 * recalculado a partir do tamanho do conteudo (charsPerPage igual ao frontend).
 */
@Service
public class ReadingProgressService {

    private final ReadingProgressRepository repository;
    private final SummaryService summaryService;

    @Value("${studynotify.reading.chars-per-page:4000}")
    private int charsPerPage = 4000;

    public ReadingProgressService(ReadingProgressRepository repository, SummaryService summaryService) {
        this.repository = repository;
        this.summaryService = summaryService;
    }

    public int totalPages(String content) {
        if (content == null || content.isEmpty()) return 1;
        int perPage = charsPerPage > 0 ? charsPerPage : 4000;
        return Math.max(1, (int) Math.ceil(content.length() / (double) perPage));
    }

    @Transactional
    public ReadingProgress progress(Long summaryId) {
        Summary summary = summaryService.findById(summaryId);
        int total = totalPages(summary.getContent());
        ReadingProgress rp = repository.findBySummaryId(summaryId).orElseGet(() -> newProgress(summaryId, total));
        boolean changed = false;
        if (rp.getTotalPages() != total) {
            rp.setTotalPages(total);
            changed = true;
        }
        if (rp.getCurrentPage() > total) {
            rp.setCurrentPage(total);
            changed = true;
        }
        if (changed) {
            rp.setStatus(statusFor(rp.getCurrentPage(), total));
            rp.setUpdatedAt(LocalDateTime.now());
            rp = repository.save(rp);
        }
        return rp;
    }

    @Transactional
    public ReadingProgress page(Long summaryId, int page) {
        Summary summary = summaryService.findById(summaryId);
        int total = totalPages(summary.getContent());
        ReadingProgress rp = repository.findBySummaryId(summaryId).orElseGet(() -> newProgress(summaryId, total));
        rp.setTotalPages(total);
        int clamped = Math.max(0, Math.min(page, total));
        rp.setCurrentPage(clamped);
        rp.setStatus(statusFor(clamped, total));
        rp.setUpdatedAt(LocalDateTime.now());
        return repository.save(rp);
    }

    @Transactional
    public ReadingProgress complete(Long summaryId) {
        Summary summary = summaryService.findById(summaryId);
        int total = totalPages(summary.getContent());
        ReadingProgress rp = repository.findBySummaryId(summaryId).orElseGet(() -> newProgress(summaryId, total));
        rp.setTotalPages(total);
        rp.setCurrentPage(total);
        rp.setStatus(ReadingProgress.STATUS_DONE);
        rp.setUpdatedAt(LocalDateTime.now());
        return repository.save(rp);
    }

    public ReadingProgress find(Long summaryId) {
        return repository.findBySummaryId(summaryId).orElse(null);
    }

    public java.util.List<ReadingProgress> findAll() {
        return repository.findAll();
    }

    public int currentPage(Long summaryId) {
        ReadingProgress rp = summaryId == null ? null : repository.findBySummaryId(summaryId).orElse(null);
        return rp == null ? 0 : rp.getCurrentPage();
    }

    private ReadingProgress newProgress(Long summaryId, int total) {
        ReadingProgress rp = new ReadingProgress();
        rp.setSummaryId(summaryId);
        rp.setTotalPages(total);
        rp.setCurrentPage(0);
        rp.setStatus(ReadingProgress.STATUS_NOT_STARTED);
        rp.setUpdatedAt(LocalDateTime.now());
        return rp;
    }

    private static String statusFor(int currentPage, int total) {
        if (currentPage <= 0) return ReadingProgress.STATUS_NOT_STARTED;
        if (currentPage >= total) return ReadingProgress.STATUS_DONE;
        return ReadingProgress.STATUS_READING;
    }
}
