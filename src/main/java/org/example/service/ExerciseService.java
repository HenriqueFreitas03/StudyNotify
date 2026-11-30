package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ExerciseService {

    private final ExerciseRepository repository;
    private final TopicService topicService;

    public ExerciseService(ExerciseRepository repository, TopicService topicService) {
        this.repository = repository;
        this.topicService = topicService;
    }

    public List<Exercise> findAll() { return repository.findAll(); }

    public List<Exercise> findAll(Long topicId, String difficulty) {
        boolean hasDifficulty = difficulty != null && !difficulty.isBlank();
        if (topicId == null) {
            if (!hasDifficulty) return repository.findAll();
            return repository.findByDifficultyIgnoreCase(difficulty);
        }
        if (!hasDifficulty) return repository.findByTopicId(topicId);
        return repository.findByTopicIdAndDifficultyIgnoreCase(topicId, difficulty);
    }

    public Exercise findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Exercise not found: " + id));
    }

    private boolean isDifficulty(String s) {
        if (s == null) return false;
        String v = s.trim().toUpperCase();
        return v.equals("EASY") || v.equals("MEDIUM") || v.equals("HARD");
    }

    private String normalizeDifficulty(String d) {
        if (d == null || d.isBlank()) return "MEDIUM";
        String v = d.trim().toUpperCase();
        if (v.equals("EASY") || v.equals("MEDIUM") || v.equals("HARD")) return v;
        return "MEDIUM";
    }

    private void applyDifficultyCategory(Exercise e, String difficultyInput, String categoryInput) {
        String diff = null;
        String cat = null;
        if (isDifficulty(difficultyInput)) diff = normalizeDifficulty(difficultyInput);
        else if (difficultyInput != null) cat = difficultyInput;
        if (isDifficulty(categoryInput)) diff = normalizeDifficulty(categoryInput);
        else if (categoryInput != null) cat = categoryInput;
        if (diff == null) diff = "MEDIUM";
        e.setDifficulty(diff);
        if (cat != null) e.setCategory(cat);
    }

    @Transactional
    public Exercise create(String title, String description, String starterCode, String solution,
                          String difficulty, String category, List<String> tags, Long topicId) {
        Exercise e = new Exercise();
        e.setTitle(title == null ? null : title.trim());
        e.setDescription(description);
        e.setStarterCode(starterCode);
        e.setSolution(solution);
        applyDifficultyCategory(e, difficulty, category);
        e.setTags(tags);
        if (topicId != null) e.setTopic(topicService.findById(topicId));
        return repository.save(e);
    }

    @Transactional
    public Exercise update(Long id, String title, String description, String starterCode, String solution,
                          String difficulty, String category, List<String> tags, Long topicId, Boolean clearTopic) {
        Exercise e = findById(id);
        if (title != null && !title.isBlank()) e.setTitle(title.trim());
        if (description != null) e.setDescription(description);
        if (starterCode != null) e.setStarterCode(starterCode);
        if (solution != null) e.setSolution(solution);
        if (difficulty != null || category != null) {
            applyDifficultyCategory(e, difficulty, category);
        }
        if (tags != null) e.setTags(tags);
        if (Boolean.TRUE.equals(clearTopic)) e.setTopic(null);
        else if (topicId != null) e.setTopic(topicService.findById(topicId));
        return repository.save(e);
    }

    @Transactional
    public void delete(Long id) { repository.deleteById(id); }
}
