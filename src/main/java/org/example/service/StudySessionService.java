package org.example.service;

import org.example.entity.StudySession;
import org.example.entity.Topic;
import org.example.repository.StudySessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StudySessionService {

    private final StudySessionRepository repository;
    private final TopicService topicService;

    public StudySessionService(StudySessionRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
    }

    public List<StudySession> findAll() { return repository.findAll(); }

    public StudySession findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Session not found: " + id));
    }

    @Transactional
    public StudySession create(Long topicId, LocalDateTime startTime, LocalDateTime endTime,
                              Integer durationMinutes, StudySession.Type type, String notes) {
        StudySession s = new StudySession();
        if (topicId != null) s.setTopic(topicService.findById(topicId));
        s.setStartTime(startTime == null ? LocalDateTime.now() : startTime);
        s.setEndTime(endTime);
        if (durationMinutes == null && startTime != null && endTime != null) {
            durationMinutes = (int) java.time.Duration.between(startTime, endTime).toMinutes();
        }
        s.setDurationMinutes(durationMinutes);
        s.setType(type == null ? StudySession.Type.FOCUS : type);
        s.setNotes(notes);
        return repository.save(s);
    }

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }

    public int totalFocusMinutes() {
        Integer v = repository.totalFocusMinutes(StudySession.Type.FOCUS);
        return v == null ? 0 : v;
    }
}
