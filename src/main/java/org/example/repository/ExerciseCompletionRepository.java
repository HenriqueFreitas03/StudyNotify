package org.example.repository;

import org.example.entity.ExerciseCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExerciseCompletionRepository extends JpaRepository<ExerciseCompletion, Long> {
    Optional<ExerciseCompletion> findByExerciseId(Long exerciseId);
    boolean existsByExerciseId(Long exerciseId);
}
