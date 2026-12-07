package org.example.repository;

import org.example.entity.Roadmap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoadmapRepository extends JpaRepository<Roadmap, Long> {
    Optional<Roadmap> findBySlugIgnoreCase(String slug);
    List<Roadmap> findAllByOrderByAreaAscTitleAsc();
}