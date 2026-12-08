package org.example.repository;

import org.example.entity.StudyGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudyGoalRepository extends JpaRepository<StudyGoal, Long> {
    Optional<StudyGoal> findTopByOrderByIdAsc();
}
