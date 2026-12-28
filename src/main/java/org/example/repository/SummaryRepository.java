package org.example.repository;

import org.example.entity.Summary;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SummaryRepository extends JpaRepository<Summary, Long> {
    @EntityGraph(attributePaths = "topic")
    @Query("select s from Summary s where s.id = :id")
    Optional<Summary> findWithTopicById(@Param("id") Long id);

    @EntityGraph(attributePaths = "topic")
    @Query("select s from Summary s where lower(s.title) = lower(:title)")
    Optional<Summary> findFirstWithTopicByTitleIgnoreCase(@Param("title") String title);

    List<Summary> findByTopicId(Long topicId);
    List<Summary> findBySourceUrl(String sourceUrl);
    List<Summary> findByTopicIdAndSourceUrl(Long topicId, String sourceUrl);
    List<Summary> findByProcessingStatusIgnoreCase(String status);
    boolean existsByTopicIdAndTitleIgnoreCase(Long topicId, String title);
    Optional<Summary> findFirstByTitleIgnoreCase(String title);
}
