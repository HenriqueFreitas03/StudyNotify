package org.example.repository;

import org.example.entity.QuestionDraft;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionDraftRepository extends JpaRepository<QuestionDraft, Long> {
    List<QuestionDraft> findByTopicId(Long topicId);
    List<QuestionDraft> findByStatus(String status);
}
