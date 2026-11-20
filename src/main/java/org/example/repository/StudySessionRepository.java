package org.example.repository;

import org.example.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    @Query("select coalesce(sum(s.durationMinutes),0) from StudySession s where s.type = org.example.entity.StudySession$Type.FOCUS")
    Integer totalFocusMinutes();
}
