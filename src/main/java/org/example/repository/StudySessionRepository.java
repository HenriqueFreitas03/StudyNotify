package org.example.repository;

import org.example.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    @Query("select coalesce(sum(s.durationMinutes),0) from StudySession s where s.type = org.example.entity.StudySession$Type.FOCUS")
    Integer totalFocusMinutes();

    @Query("select coalesce(sum(s.durationMinutes),0) from StudySession s where s.type = org.example.entity.StudySession$Type.FOCUS and s.startTime >= :since")
    Integer totalFocusMinutesSince(@Param("since") LocalDateTime since);

    List<StudySession> findByStartTimeAfterOrderByStartTimeDesc(LocalDateTime since);
}
