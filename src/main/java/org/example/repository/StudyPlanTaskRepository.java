package org.example.repository;

import org.example.entity.StudyPlanTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyPlanTaskRepository extends JpaRepository<StudyPlanTask, Long> {
    List<StudyPlanTask> findByPlan_IdOrderByOrderIndexAscIdAsc(Long planId);
    long countByPlan_Id(Long planId);
}
