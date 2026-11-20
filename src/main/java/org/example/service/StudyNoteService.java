package org.example.service;

import org.example.entity.StudyNote;
import org.example.entity.Topic;
import org.example.repository.StudyNoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudyNoteService {

    private final StudyNoteRepository repository;
    private final TopicService topicService;

    public StudyNoteService(StudyNoteRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
    }

    public List<StudyNote> findAll() { return repository.findAll(); }

    public StudyNote findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Note not found: " + id));
    }

    @Transactional
    public StudyNote create(String title, String content, Long topicId) {
        StudyNote n = new StudyNote();
        n.setTitle(title.trim());
        n.setContent(content);
        if (topicId != null) n.setTopic(topicService.findById(topicId));
        return repository.save(n);
    }

    @Transactional
    public StudyNote update(Long id, String title, String content, Long topicId, Boolean clearTopic) {
        StudyNote n = findById(id);
        if (title != null && !title.isBlank()) n.setTitle(title.trim());
        if (content != null) n.setContent(content);
        if (Boolean.TRUE.equals(clearTopic)) n.setTopic(null);
        else if (topicId != null) n.setTopic(topicService.findById(topicId));
        return repository.save(n);
    }

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }
}
