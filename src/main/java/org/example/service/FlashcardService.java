package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Topic;
import org.example.repository.FlashcardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FlashcardService {

    private final FlashcardRepository repository;
    private final TopicService topicService;

    public FlashcardService(FlashcardRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
    }

    public List<Flashcard> findAll() { return repository.findAll(); }

    public List<Flashcard> findAll(Long topicId) {
        if (topicId == null) return findAll();
        return repository.findAll().stream()
                .filter(f -> f.getTopic() != null && topicId.equals(f.getTopic().getId()))
                .toList();
    }

    public List<Flashcard> findDue(Long topicId) {
        LocalDate today = LocalDate.now();
        if (topicId == null) return repository.findDue(today);
        return repository.findDueByTopic(today, topicId);
    }

    public long countDue() {
        return repository.countDue(LocalDate.now());
    }

    public Flashcard findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Flashcard not found: " + id));
    }

    private String normalizeDifficulty(String d) {
        if (d == null || d.isBlank()) return "MEDIUM";
        String v = d.trim().toUpperCase();
        if (v.equals("EASY") || v.equals("MEDIUM") || v.equals("HARD")) return v;
        return "MEDIUM";
    }

    @Transactional
    public Flashcard create(String front, String back, Long topicId) {
        return create(front, back, null, null, topicId);
    }

    @Transactional
    public Flashcard create(String front, String back, String difficulty, List<String> tags, Long topicId) {
        Flashcard f = new Flashcard();
        f.setFront(front.trim());
        f.setBack(back);
        f.setDifficulty(normalizeDifficulty(difficulty));
        f.setTags(tags);
        f.setDueDate(LocalDate.now());
        f.setEaseFactor(2.5);
        f.setIntervalDays(0);
        f.setRepetitions(0);
        if (topicId != null) f.setTopic(topicService.findById(topicId));
        return repository.save(f);
    }

    @Transactional
    public Flashcard update(Long id, String front, String back, Long topicId, Boolean clearTopic) {
        return update(id, front, back, null, null, topicId, clearTopic);
    }

    @Transactional
    public Flashcard update(Long id, String front, String back, String difficulty, List<String> tags,
                           Long topicId, Boolean clearTopic) {
        Flashcard f = findById(id);
        if (front != null && !front.isBlank()) f.setFront(front.trim());
        if (back != null) f.setBack(back);
        if (difficulty != null) f.setDifficulty(normalizeDifficulty(difficulty));
        if (tags != null) f.setTags(tags);
        if (Boolean.TRUE.equals(clearTopic)) f.setTopic(null);
        else if (topicId != null) f.setTopic(topicService.findById(topicId));
        return repository.save(f);
    }

    /**
     * SM-2 simplificado. quality: 0-5 (0=blackout, 3=ok, 5=perfect)
     */
    @Transactional
    public Flashcard review(Long id, int quality) {
        Flashcard f = findById(id);
        int q = Math.max(0, Math.min(5, quality));
        if (q < 3) {
            f.setRepetitions(0);
            f.setIntervalDays(1);
        } else {
            int reps = f.getRepetitions();
            int nextInterval;
            if (reps == 0) nextInterval = 1;
            else if (reps == 1) nextInterval = 6;
            else nextInterval = Math.max(1, (int) Math.round(f.getIntervalDays() * f.getEaseFactor()));
            f.setRepetitions(reps + 1);
            f.setIntervalDays(nextInterval);
        }
        double ef = f.getEaseFactor() + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
        f.setEaseFactor(Math.max(1.3, ef));
        f.setDueDate(LocalDate.now().plusDays(Math.max(1, f.getIntervalDays())));
        f.setLastReviewedAt(LocalDateTime.now());
        return repository.save(f);
    }

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }
}
