package org.example.service;

import org.example.dto.QuestionMetrics;
import org.example.dto.TopicMetrics;
import org.example.entity.Question;
import org.example.entity.QuestionAttempt;
import org.example.entity.Topic;
import org.example.repository.QuestionAttemptRepository;
import org.example.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionAttemptRepository attemptRepository;
    private final TopicService topicService;

    public QuestionService(QuestionRepository questionRepository,
                          QuestionAttemptRepository attemptRepository,
                          TopicService topicService) {
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.topicService = topicService;
    }

    public List<Question> findAll(Long topicId, String category) {
        if (topicId != null) {
            return questionRepository.findByTopicId(topicId);
        }
        if (category != null && !category.isBlank()) {
            return questionRepository.findByCategoryIgnoreCase(category);
        }
        return questionRepository.findAll();
    }

    public Question findById(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Question not found: " + id));
    }

    @Transactional
    public Question create(String text, List<String> options, int correctAnswer,
                          String explanation, String category, Long topicId) {
        Question q = new Question();
        q.setText(text.trim());
        q.setOptions(options == null ? new ArrayList<>() : new ArrayList<>(options));
        q.setCorrectAnswer(correctAnswer);
        q.setExplanation(explanation);
        q.setCategory(category);
        if (topicId != null) {
            q.setTopic(topicService.findById(topicId));
        }
        return questionRepository.save(q);
    }

    @Transactional
    public Question update(Long id, String text, List<String> options, Integer correctAnswer,
                           String explanation, String category, Long topicId, Boolean clearTopic) {
        Question q = findById(id);
        if (text != null && !text.isBlank()) q.setText(text.trim());
        if (options != null) q.setOptions(new ArrayList<>(options));
        if (correctAnswer != null) q.setCorrectAnswer(correctAnswer);
        if (explanation != null) q.setExplanation(explanation);
        if (category != null) q.setCategory(category);
        if (Boolean.TRUE.equals(clearTopic)) {
            q.setTopic(null);
        } else if (topicId != null) {
            q.setTopic(topicService.findById(topicId));
        }
        return questionRepository.save(q);
    }

    @Transactional
    public void delete(Long id) {
        questionRepository.deleteById(id);
    }

    @Transactional
    public QuestionAttempt answer(Long questionId, int chosenOption) {
        Question q = findById(questionId);
        QuestionAttempt attempt = new QuestionAttempt();
        attempt.setQuestion(q);
        attempt.setChosenOption(chosenOption);
        attempt.setCorrect(chosenOption == q.getCorrectAnswer());
        return attemptRepository.save(attempt);
    }

    public List<Question> quiz(Long topicId, String category, boolean onlyWrong, Integer limit) {
        List<Question> base;
        if (onlyWrong) {
            base = questionRepository.findWrongQuestions();
            if (topicId != null) {
                base = base.stream().filter(q -> q.getTopic() != null && topicId.equals(q.getTopic().getId())).toList();
            }
            if (category != null && !category.isBlank()) {
                base = base.stream().filter(q -> category.equalsIgnoreCase(q.getCategory())).toList();
            }
        } else {
            base = findAll(topicId, category);
        }
        if (limit != null && limit > 0 && base.size() > limit) {
            return base.subList(0, limit);
        }
        return base;
    }

    public List<Question> wrongQuestions() {
        return questionRepository.findWrongQuestions();
    }

    public QuestionMetrics metrics() {
        List<Question> all = questionRepository.findAll();
        long totalQuestions = all.size();
        long answeredDistinct = attemptRepository.countDistinctQuestionsAnswered();
        long correctAttempts = attemptRepository.countByCorrectTrue();
        long totalAttempts = attemptRepository.count();
        double accuracy = totalAttempts == 0 ? 0.0 : (correctAttempts * 100.0 / totalAttempts);

        List<TopicMetrics> byTopic = new ArrayList<>();
        for (Topic t : topicService.findAll()) {
            List<Question> tq = all.stream()
                    .filter(q -> q.getTopic() != null && t.getId().equals(q.getTopic().getId()))
                    .toList();
            long tqTotal = tq.size();
            long tqAnswered = 0;
            long tqCorrect = 0;
            long tqAttempts = 0;
            for (Question q : tq) {
                List<QuestionAttempt> attempts = attemptRepository.findByQuestionId(q.getId());
                tqAnswered += attempts.isEmpty() ? 0 : 1;
                for (QuestionAttempt a : attempts) {
                    tqAttempts++;
                    if (a.isCorrect()) tqCorrect++;
                }
            }
            double tqAccuracy = tqAttempts == 0 ? 0.0 : (tqCorrect * 100.0 / tqAttempts);
            byTopic.add(new TopicMetrics(t.getId(), t.getName(), tqTotal, tqAnswered, tqCorrect, tqAccuracy));
        }
        // questions without topic
        List<Question> noTopic = all.stream().filter(q -> q.getTopic() == null).toList();
        if (!noTopic.isEmpty()) {
            long ntAnswered = 0, ntCorrect = 0, ntAttempts = 0;
            for (Question q : noTopic) {
                List<QuestionAttempt> attempts = attemptRepository.findByQuestionId(q.getId());
                ntAnswered += attempts.isEmpty() ? 0 : 1;
                for (QuestionAttempt a : attempts) {
                    ntAttempts++;
                    if (a.isCorrect()) ntCorrect++;
                }
            }
            double ntAccuracy = ntAttempts == 0 ? 0.0 : (ntCorrect * 100.0 / ntAttempts);
            byTopic.add(new TopicMetrics(null, "Sem tópico", noTopic.size(), ntAnswered, ntCorrect, ntAccuracy));
        }

        return new QuestionMetrics(totalQuestions, answeredDistinct, correctAttempts, accuracy, byTopic);
    }

    public long countAnsweredQuestions() {
        return attemptRepository.countDistinctQuestionsAnswered();
    }

    public long countCorrectAnswers() {
        return attemptRepository.countByCorrectTrue();
    }

    public double accuracyPercent() {
        long total = attemptRepository.count();
        if (total == 0) return 0.0;
        return attemptRepository.countByCorrectTrue() * 100.0 / total;
    }
}
