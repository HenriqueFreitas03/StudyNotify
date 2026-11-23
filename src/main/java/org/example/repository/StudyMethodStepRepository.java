package org.example.repository;

import org.example.entity.StudyMethodStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyMethodStepRepository extends JpaRepository<StudyMethodStep, Long> {
    List<StudyMethodStep> findByMethodIdOrderByStepOrderAsc(Long methodId);
}
