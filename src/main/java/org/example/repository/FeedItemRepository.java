package org.example.repository;

import org.example.entity.FeedItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedItemRepository extends JpaRepository<FeedItem, Long> {
    boolean existsByLink(String link);

    List<FeedItem> findAllByOrderByCreatedAtDesc();

    List<FeedItem> findByTopicId(Long topicId);

    void deleteBySource(org.example.entity.FeedSource source);
}
