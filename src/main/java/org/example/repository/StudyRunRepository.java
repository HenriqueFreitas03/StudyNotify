package org.example.repository;

import org.example.entity.StudyRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyRunRepository extends JpaRepository<StudyRun, Long> {
    List<StudyRun> findAllByOrderByStartedAtDesc();
}
