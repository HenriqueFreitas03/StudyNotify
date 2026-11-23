package org.example.repository;

import org.example.entity.StudyMethod;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyMethodRepository extends JpaRepository<StudyMethod, Long> {
}
