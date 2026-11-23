package org.example.service;

import org.example.entity.Question;
import org.example.entity.QuestionDraft;
import org.example.entity.Topic;
import org.example.repository.QuestionDraftRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuestionDraftService {

    private final QuestionDraftRepository repository;
    private final QuestionService questionService;
    private final TopicService topicService;

    public QuestionDraftService(QuestionDraftRepository repository,
                               QuestionService questionService,
                               TopicService topicService) {
        this.repository = repository;
        this.questionService = questionService;
        this.topicService = topicService;
    }

    public List<QuestionDraft> findAll(Long topicId, String status) {
        if (topicId != null && status != null && !status.isBlank()) {
            return repository.findByTopicId(topicId).stream()
                    .filter(d -> status.equalsIgnoreCase(d.getStatus())).toList();
        }
        if (topicId != null) return repository.findByTopicId(topicId);
        if (status != null && !status.isBlank()) {
            return repository.findAll().stream()
                    .filter(d -> status.equalsIgnoreCase(d.getStatus())).toList();
        }
        return repository.findAll();
    }

    public QuestionDraft findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("QuestionDraft not found: " + id));
    }

    @Transactional
    public QuestionDraft create(String text, List<String> options, int correctAnswer,
                               String explanation, String category, Long topicId, String status) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("text is required");
        List<String> opts = options == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(options);
        if (!opts.isEmpty() && (correctAnswer < 0 || correctAnswer >= opts.size())) {
            throw new IllegalArgumentException("correctAnswer out of range");
        }
        QuestionDraft d = new QuestionDraft();
        d.setText(text.trim());
        d.setOptions(opts);
        d.setCorrectAnswer(correctAnswer);
        d.setExplanation(explanation);
        d.setCategory(category);
        if (status != null && !status.isBlank()) d.setStatus(status);
        if (topicId != null) d.setTopic(topicService.findById(topicId));
        return repository.save(d);
    }

    @Transactional
    public Question approve(Long id) {
        QuestionDraft d = findById(id);
        if (d.getStatus() == null || !"DRAFT".equalsIgnoreCase(d.getStatus())) {
            throw new IllegalArgumentException("Only DRAFT can be approved");
        }
        Question q = questionService.create(d.getText(), d.getOptions(), d.getCorrectAnswer(),
                d.getExplanation(), d.getCategory(),
                d.getTopic() == null ? null : d.getTopic().getId());
        d.setStatus("APPROVED");
        repository.save(d);
        return q;
    }

    @Transactional
    public void reject(Long id) {
        QuestionDraft d = findById(id);
        if (d.getStatus() == null || !"DRAFT".equalsIgnoreCase(d.getStatus())) {
            throw new IllegalArgumentException("Only DRAFT can be rejected");
        }
        d.setStatus("REJECTED");
        repository.save(d);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }
}
