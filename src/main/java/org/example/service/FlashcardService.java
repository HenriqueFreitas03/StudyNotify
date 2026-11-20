package org.example.service;

import org.example.entity.Flashcard;
import org.example.entity.Topic;
import org.example.repository.FlashcardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public Flashcard findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Flashcard not found: " + id));
    }

    @Transactional
    public Flashcard create(String front, String back, Long topicId) {
        Flashcard f = new Flashcard();
        f.setFront(front.trim());
        f.setBack(back);
        if (topicId != null) f.setTopic(topicService.findById(topicId));
        return repository.save(f);
    }

    @Transactional
    public Flashcard update(Long id, String front, String back, Long topicId, Boolean clearTopic) {
        Flashcard f = findById(id);
        if (front != null && !front.isBlank()) f.setFront(front.trim());
        if (back != null) f.setBack(back);
        if (Boolean.TRUE.equals(clearTopic)) f.setTopic(null);
        else if (topicId != null) f.setTopic(topicService.findById(topicId));
        return repository.save(f);
    }

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }
}
