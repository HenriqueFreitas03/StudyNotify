package org.example.repository;

import org.example.entity.ExerciseCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ExerciseCompletionRepository extends JpaRepository<ExerciseCompletion, Long> {
    Optional<ExerciseCompletion> findByExerciseId(Long exerciseId);
    boolean existsByExerciseId(Long exerciseId);

    @Query("select count(ec) from ExerciseCompletion ec join Exercise ex on ex.id = ec.exerciseId "
            + "where ec.completedAt >= :since and ex.topic.id = :topicId")
    long countCompletedByTopicSince(@Param("since") LocalDateTime since, @Param("topicId") Long topicId);
}
