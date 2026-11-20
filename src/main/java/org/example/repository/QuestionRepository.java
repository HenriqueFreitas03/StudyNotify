package org.example.repository;

import org.example.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByTopicId(Long topicId);

    List<Question> findByCategoryIgnoreCase(String category);

    @Query("select distinct q from Question q join QuestionAttempt a on a.question = q where a.correct = false")
    List<Question> findWrongQuestions();
}
