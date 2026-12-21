package org.example.service;

import org.example.entity.ExerciseCompletion;
import org.example.repository.ExerciseCompletionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExerciseCompletionService {

    private final ExerciseCompletionRepository repository;
    private final ExerciseService exerciseService;

    public ExerciseCompletionService(ExerciseCompletionRepository repository, ExerciseService exerciseService) {
        this.repository = repository;
        this.exerciseService = exerciseService;
    }

    @Transactional
    public ExerciseCompletion complete(Long exerciseId, String note, String url) {
        exerciseService.findById(exerciseId); // 404 se o exercicio nao existir
        ExerciseCompletion completion = repository.findByExerciseId(exerciseId)
                .orElseGet(ExerciseCompletion::new);
        completion.setExerciseId(exerciseId);
        completion.setCompletedAt(LocalDateTime.now());
        if (note != null) completion.setNote(note);
        if (url != null) completion.setUrl(url);
        return repository.save(completion);
    }

    @Transactional
    public void undo(Long exerciseId) {
        repository.findByExerciseId(exerciseId).ifPresent(repository::delete);
    }

    public boolean isCompleted(Long exerciseId) {
        return exerciseId != null && repository.existsByExerciseId(exerciseId);
    }

    public List<Long> completedIds() {
        return repository.findAll().stream()
                .map(ExerciseCompletion::getExerciseId)
                .toList();
    }
}
