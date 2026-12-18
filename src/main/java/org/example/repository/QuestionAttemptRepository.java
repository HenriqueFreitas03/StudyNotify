package org.example.repository;

import org.example.entity.QuestionAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionAttemptRepository extends JpaRepository<QuestionAttempt, Long> {
    long countByQuestionId(Long questionId);
    long countByQuestionIdAndCorrectTrue(Long questionId);

    @Query("select count(a) from QuestionAttempt a")
    long countAll();

    @Query("select count(a) from QuestionAttempt a where a.correct = true")
    long countCorrect();

    @Query("select count(distinct a.question.id) from QuestionAttempt a")
    long countDistinctQuestionsAnswered();

    @Query("select count(a) from QuestionAttempt a where a.correct = true")
    long countByCorrectTrue();

    @Query("select count(a) from QuestionAttempt a where a.question.topic.id = :topicId")
    long countByTopicId(@Param("topicId") Long topicId);

    @Query("select count(a) from QuestionAttempt a where a.question.topic.id = :topicId and a.correct = true")
    long countCorrectByTopicId(@Param("topicId") Long topicId);

    @Query("select count(a) from QuestionAttempt a where a.createdAt >= :since")
    long countSince(@Param("since") java.time.LocalDateTime since);

    @Query("select count(a) from QuestionAttempt a where a.createdAt >= :since and a.question.topic.id = :topicId")
    long countSinceAndTopic(@Param("since") java.time.LocalDateTime since, @Param("topicId") Long topicId);

    @Query("select count(a) from QuestionAttempt a where a.correct = true and a.createdAt >= :since")
    long countCorrectSince(@Param("since") java.time.LocalDateTime since);

    @Query("select count(a) from QuestionAttempt a where a.correct = true and a.createdAt >= :since and a.question.topic.id = :topicId")
    long countCorrectSinceAndTopic(@Param("since") java.time.LocalDateTime since, @Param("topicId") Long topicId);
}
