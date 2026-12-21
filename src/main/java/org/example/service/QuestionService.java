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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    private boolean isDifficulty(String s) {
        if (s == null) return false;
        String v = s.trim().toUpperCase();
        return v.equals("EASY") || v.equals("MEDIUM") || v.equals("HARD");
    }

    private String normalizeDifficulty(String d) {
        if (d == null || d.isBlank()) return "MEDIUM";
        String v = d.trim().toUpperCase();
        if (v.equals("EASY") || v.equals("MEDIUM") || v.equals("HARD")) return v;
        return "MEDIUM";
    }

    private void applyDifficultyCategory(Question q, String difficultyInput, String categoryInput) {
        if (isDifficulty(difficultyInput)) q.setDifficulty(normalizeDifficulty(difficultyInput));
        else if (difficultyInput != null && !difficultyInput.isBlank() && q.getCategory() == null) q.setCategory(difficultyInput);
        if (isDifficulty(categoryInput)) q.setDifficulty(normalizeDifficulty(categoryInput));
        else if (categoryInput != null) q.setCategory(categoryInput);
        if (q.getDifficulty() == null) q.setDifficulty("MEDIUM");
    }

    @Transactional
    public Question create(String text, List<String> options, int correctAnswer,
                          String explanation, String category, Long topicId) {
        return create(text, options, correctAnswer, explanation, category, null, null, null, null, topicId);
    }

    @Transactional
    public Question create(String text, List<String> options, int correctAnswer,
                          String explanation, String category, String difficulty, List<String> tags, Long topicId) {
        return create(text, options, correctAnswer, explanation, category, difficulty, tags, null, null, topicId);
    }

    @Transactional
    public Question create(String text, List<String> options, int correctAnswer,
                          String explanation, String category, String difficulty, List<String> tags,
                          String type, String codeSnippet, Long topicId) {
        List<String> opts = options == null ? new ArrayList<>() : new ArrayList<>(options);
        if (!opts.isEmpty() && (correctAnswer < 0 || correctAnswer >= opts.size())) {
            throw new IllegalArgumentException("correctAnswer fora do intervalo das opções");
        }
        Question q = new Question();
        q.setText(text.trim());
        q.setOptions(opts);
        q.setCorrectAnswer(correctAnswer);
        q.setExplanation(explanation);
        applyDifficultyCategory(q, difficulty, category);
        q.setTags(tags);
        if (type != null) q.setType(type);
        q.setCodeSnippet(codeSnippet);
        if (topicId != null) {
            q.setTopic(topicService.findById(topicId));
        }
        return questionRepository.save(q);
    }

    @Transactional
    public Question update(Long id, String text, List<String> options, Integer correctAnswer,
                           String explanation, String category, Long topicId, Boolean clearTopic) {
        return update(id, text, options, correctAnswer, explanation, category, null, null, null, null, topicId, clearTopic);
    }

    @Transactional
    public Question update(Long id, String text, List<String> options, Integer correctAnswer,
                           String explanation, String category, String difficulty, List<String> tags,
                           Long topicId, Boolean clearTopic) {
        return update(id, text, options, correctAnswer, explanation, category, difficulty, tags, null, null, topicId, clearTopic);
    }

    @Transactional
    public Question update(Long id, String text, List<String> options, Integer correctAnswer,
                           String explanation, String category, String difficulty, List<String> tags,
                           String type, String codeSnippet, Long topicId, Boolean clearTopic) {
        Question q = findById(id);
        if (text != null && !text.isBlank()) q.setText(text.trim());
        if (options != null) q.setOptions(new ArrayList<>(options));
        if (correctAnswer != null) q.setCorrectAnswer(correctAnswer);
        if (explanation != null) q.setExplanation(explanation);
        if (difficulty != null || category != null) {
            applyDifficultyCategory(q, difficulty, category);
        }
        if (tags != null) q.setTags(tags);
        if (type != null) q.setType(type);
        if (codeSnippet != null) q.setCodeSnippet(codeSnippet);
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
        List<String> opts = q.getOptions();
        if (opts != null && !opts.isEmpty() && (chosenOption < 0 || chosenOption >= opts.size())) {
            throw new IllegalArgumentException("chosenOption fora do intervalo das opções");
        }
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

        // Adaptive ordering: wrong > never-answered > others, with recency/attempt stats.
        java.util.Set<Long> wrongIds = new java.util.HashSet<>();
        for (Question q : questionRepository.findWrongQuestions()) {
            if (q.getId() != null) wrongIds.add(q.getId());
        }
        java.util.Map<Long, long[]> stats = new java.util.HashMap<>(); // [total, correct, lastAttemptEpoch]
        for (QuestionAttempt a : attemptRepository.findAll()) {
            if (a.getQuestion() == null || a.getQuestion().getId() == null) continue;
            long[] s = stats.computeIfAbsent(a.getQuestion().getId(), k -> new long[]{0, 0, Long.MIN_VALUE});
            s[0]++;
            if (a.isCorrect()) s[1]++;
            if (a.getCreatedAt() != null) {
                long t = a.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                if (t > s[2]) s[2] = t;
            }
        }
        List<Question> ordered = new ArrayList<>(base);
        ordered.sort((a, b) -> {
            int sa = scoreQuestion(a, wrongIds, stats);
            int sb = scoreQuestion(b, wrongIds, stats);
            if (sa != sb) return Integer.compare(sb, sa); // higher first
            // older last attempt first
            long la = stats.containsKey(a.getId()) ? stats.get(a.getId())[2] : Long.MIN_VALUE;
            long lb = stats.containsKey(b.getId()) ? stats.get(b.getId())[2] : Long.MIN_VALUE;
            if (la != lb) return Long.compare(la, lb);
            return Long.compare(a.getId() == null ? 0 : a.getId(), b.getId() == null ? 0 : b.getId());
        });
        if (limit != null && limit > 0 && ordered.size() > limit) {
            return ordered.subList(0, limit);
        }
        return ordered;
    }

    private int scoreQuestion(Question q, java.util.Set<Long> wrongIds, java.util.Map<Long, long[]> stats) {
        if (q == null || q.getId() == null) return 0;
        long[] s = stats.get(q.getId());
        boolean never = (s == null || s[0] == 0);
        boolean wrong = wrongIds.contains(q.getId());
        int score = 0;
        if (wrong) score += 100;
        if (never) score += 60;
        if (s != null && s[0] > 0) {
            double accuracy = (double) s[1] / (double) s[0];
            score += (int) Math.round((1.0 - accuracy) * 30); // lower accuracy => higher priority
        }
        // small recency boost for stale items
        long last = (s == null) ? Long.MIN_VALUE : s[2];
        if (last == Long.MIN_VALUE) score += 10;
        return score;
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

        List<QuestionAttempt> allAttempts = attemptRepository.findAll();
        Map<Long, List<QuestionAttempt>> attemptsByQuestion = new HashMap<>();
        for (QuestionAttempt a : allAttempts) {
            if (a.getQuestion() != null) {
                attemptsByQuestion.computeIfAbsent(a.getQuestion().getId(), k -> new ArrayList<>()).add(a);
            }
        }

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
                List<QuestionAttempt> attempts = attemptsByQuestion.getOrDefault(q.getId(), List.of());
                tqAnswered += attempts.isEmpty() ? 0 : 1;
                for (QuestionAttempt a : attempts) {
                    tqAttempts++;
                    if (a.isCorrect()) tqCorrect++;
                }
            }
            double tqAccuracy = tqAttempts == 0 ? 0.0 : (tqCorrect * 100.0 / tqAttempts);
            byTopic.add(new TopicMetrics(t.getId(), t.getName(), tqTotal, tqAnswered, tqCorrect, tqAccuracy));
        }
        List<Question> noTopic = all.stream().filter(q -> q.getTopic() == null).toList();
        if (!noTopic.isEmpty()) {
            long ntAnswered = 0, ntCorrect = 0, ntAttempts = 0;
            for (Question q : noTopic) {
                List<QuestionAttempt> attempts = attemptsByQuestion.getOrDefault(q.getId(), List.of());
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
