package org.example.repository;

import org.example.entity.FeedSource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedSourceRepository extends JpaRepository<FeedSource, Long> {
}
