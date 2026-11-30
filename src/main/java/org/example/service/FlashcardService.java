package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Topic;
import org.example.repository.FlashcardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }
}
