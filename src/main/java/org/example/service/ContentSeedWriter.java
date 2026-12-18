package org.example.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContentSeedWriter {

    private final QuestionService questionService;
    private final FlashcardService flashcardService;
    private final ExerciseService exerciseService;

    public ContentSeedWriter(QuestionService questionService,
                             FlashcardService flashcardService,
                             ExerciseService exerciseService) {
        this.questionService = questionService;
        this.flashcardService = flashcardService;
        this.exerciseService = exerciseService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean createQuestion(String text, List<String> options, int correctAnswer,
                                  String explanation, String category, Long topicId) {
        try {
            questionService.create(text, options, correctAnswer, explanation, category, topicId);
            return true;
        } catch (DataIntegrityViolationException | UnexpectedRollbackException e) {
            // seed best-effort: duplicata/atualizacao concorrente nao deve abortar o lote.
            return false;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean createQuestion(String text, List<String> options, int correctAnswer,
                                  String explanation, String category, String difficulty,
                                  List<String> tags, String type, String codeSnippet, Long topicId) {
        try {
            questionService.create(text, options, correctAnswer, explanation, category,
                    difficulty, tags, type, codeSnippet, topicId);
            return true;
        } catch (DataIntegrityViolationException | UnexpectedRollbackException e) {
            // seed best-effort: duplicata/atualizacao concorrente nao deve abortar o lote.
            return false;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean createFlashcard(String front, String back, Long topicId) {
        try {
            flashcardService.create(front, back, topicId);
            return true;
        } catch (DataIntegrityViolationException | UnexpectedRollbackException e) {
            // seed best-effort: duplicata/atualizacao concorrente nao deve abortar o lote.
            return false;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean createFlashcard(String front, String back, String difficulty,
                                   List<String> tags, Long topicId) {
        try {
            flashcardService.create(front, back, difficulty, tags, topicId);
            return true;
        } catch (DataIntegrityViolationException | UnexpectedRollbackException e) {
            // seed best-effort: duplicata/atualizacao concorrente nao deve abortar o lote.
            return false;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean createExercise(String title, String description, String starterCode,
                                  String solution, String difficulty, String category,
                                  List<String> tags, Long topicId) {
        try {
            exerciseService.create(title, description, starterCode, solution,
                    difficulty, category, tags, topicId);
            return true;
        } catch (DataIntegrityViolationException | UnexpectedRollbackException e) {
            // seed best-effort: duplicata/atualizacao concorrente nao deve abortar o lote.
            return false;
        }
    }
}
