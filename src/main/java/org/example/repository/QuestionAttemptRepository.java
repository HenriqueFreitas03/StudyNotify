package org.example.repository;

import org.example.entity.QuestionAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;

public interface QuestionAttemptRepository extends JpaRepository<QuestionAttempt, Long> {

    List<QuestionAttempt> findByQuestionId(Long questionId);

    long countByCorrectTrue();

    @Query("select count(distinct a.question.id) from QuestionAttempt a")
    long countDistinctQuestionsAnswered();
}
