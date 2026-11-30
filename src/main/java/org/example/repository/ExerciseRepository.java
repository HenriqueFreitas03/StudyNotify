package org.example.repository;

import org.example.entity.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    List<Exercise> findByTopicId(Long topicId);
    List<Exercise> findByDifficultyIgnoreCase(String difficulty);
    List<Exercise> findByTopicIdAndDifficultyIgnoreCase(Long topicId, String difficulty);
}
