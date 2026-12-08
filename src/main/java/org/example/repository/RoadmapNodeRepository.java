package org.example.repository;

import org.example.entity.RoadmapNode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoadmapNodeRepository extends JpaRepository<RoadmapNode, Long> {
    List<RoadmapNode> findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(Long roadmapId);
    Optional<RoadmapNode> findByRoadmap_IdAndTitleIgnoreCase(Long roadmapId, String title);
    long countByRoadmap_Id(Long roadmapId);
    List<RoadmapNode> findBySummary_Id(Long summaryId);

    @org.springframework.data.jpa.repository.Query("select count(n) from RoadmapNode n where n.docsUrl is not null and trim(n.docsUrl) <> ''")
    long countWithDocsUrl();

    @org.springframework.data.jpa.repository.Query("select n from RoadmapNode n where n.docsUrl is not null and trim(n.docsUrl) <> ''")
    List<RoadmapNode> findWithDocsUrl();
}
