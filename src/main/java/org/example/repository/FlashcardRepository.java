package org.example.repository;

import org.example.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    @Query("select f from Flashcard f where f.dueDate is null or f.dueDate <= :today order by f.dueDate asc, f.id asc")
    List<Flashcard> findDue(@Param("today") LocalDate today);

    @Query("select f from Flashcard f where (f.dueDate is null or f.dueDate <= :today) and f.topic.id = :topicId order by f.dueDate asc, f.id asc")
    List<Flashcard> findDueByTopic(@Param("today") LocalDate today, @Param("topicId") Long topicId);

    @Query("select count(f) from Flashcard f where f.dueDate is null or f.dueDate <= :today")
    long countDue(@Param("today") LocalDate today);

    @Query("select count(f) from Flashcard f where f.lastReviewedAt >= :since and (:topicId is null or f.topic.id = :topicId)")
    long countReviewedSince(@Param("since") java.time.LocalDateTime since, @Param("topicId") Long topicId);

    @Query("select count(f) from Flashcard f where f.topic.id = :topicId")
    long countByTopicId(@Param("topicId") Long topicId);

    List<Flashcard> findByTopicId(Long topicId);
}
