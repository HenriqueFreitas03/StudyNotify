package org.example.repository;

import org.example.entity.StudyPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyPlanRepository extends JpaRepository<StudyPlan, Long> {
    Optional<StudyPlan> findByPlanDateAndRoadmapSlug(LocalDate planDate, String roadmapSlug);
    Optional<StudyPlan> findFirstByPlanDateAndRoadmapSlugOrderByIdDesc(LocalDate planDate, String roadmapSlug);
    List<StudyPlan> findByPlanDate(LocalDate planDate);
}
