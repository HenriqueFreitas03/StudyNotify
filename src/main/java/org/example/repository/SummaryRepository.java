package org.example.repository;

import org.example.entity.Summary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SummaryRepository extends JpaRepository<Summary, Long> {
    List<Summary> findByTopicId(Long topicId);
    List<Summary> findBySourceUrl(String sourceUrl);
    List<Summary> findByTopicIdAndSourceUrl(Long topicId, String sourceUrl);
    List<Summary> findByProcessingStatusIgnoreCase(String status);
    boolean existsByTopicIdAndTitleIgnoreCase(Long topicId, String title);
    Optional<Summary> findFirstByTitleIgnoreCase(String title);
}
