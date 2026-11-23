package org.example.service;

import org.example.entity.StudyMethod;
import org.example.entity.StudyMethodStep;
import org.example.entity.StudyRun;
import org.example.repository.StudyMethodRepository;
import org.example.repository.StudyMethodStepRepository;
import org.example.repository.StudyRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.List;

@Service
public class StudyMethodService {

    private final StudyMethodRepository methodRepository;
    private final StudyMethodStepRepository stepRepository;
    private final StudyRunRepository runRepository;
    private final QuestionService questionService;
    private final SummaryService summaryService;

    public StudyMethodService(StudyMethodRepository methodRepository,
                              StudyMethodStepRepository stepRepository,
                              StudyRunRepository runRepository,
                              QuestionService questionService,
                              SummaryService summaryService) {
        this.methodRepository = methodRepository;
        this.stepRepository = stepRepository;
        this.runRepository = runRepository;
        this.questionService = questionService;
        this.summaryService = summaryService;
    }

    @PostConstruct
    @Transactional
    public void seed() {
        if (methodRepository.count() == 0) {
            StudyMethod m = createMethod("Sequencial (Pomodoro + Questoes + Textos)", "Metodo sequencial que reaproveita Pomodoro (FOCUS) e consome questoes/textos em sequencia.");
            addStep(m.getId(), "FOCUS", 25, 1, "Foco Pomodoro");
            addStep(m.getId(), "QUESTION", 15, 2, "Pratica de questoes");
            addStep(m.getId(), "TEXT", 15, 3, "Leitura de resumos/textos");
            addStep(m.getId(), "BREAK", 5, 4, "Pausa");
        }
    }

    @Transactional
    public StudyMethod createMethod(String name, String description) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        StudyMethod m = new StudyMethod();
        m.setName(name.trim());
        m.setDescription(description);
        return methodRepository.save(m);
    }

    public List<StudyMethod> findAllMethods() {
        return methodRepository.findAll();
    }

    public StudyMethod findMethod(Long id) {
        return methodRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("StudyMethod not found: " + id));
    }

    @Transactional
    public StudyMethodStep addStep(Long methodId, String type, int durationMinutes, int order, String description) {
        StudyMethod m = findMethod(methodId);
        StudyMethodStep s = new StudyMethodStep();
        s.setMethod(m);
        s.setType(type == null ? "FOCUS" : type.trim().toUpperCase());
        s.setDurationMinutes(Math.max(0, durationMinutes));
        s.setStepOrder(order <= 0 ? stepRepository.findByMethodIdOrderByStepOrderAsc(methodId).size() + 1 : order);
        s.setDescription(description);
        return stepRepository.save(s);
    }

    public List<StudyMethodStep> findSteps(Long methodId) {
        return stepRepository.findByMethodIdOrderByStepOrderAsc(methodId);
    }

    @Transactional
    public StudyRun startRun(Long methodId, Long topicId) {
        StudyMethod m = findMethod(methodId);
        StudyRun run = new StudyRun();
        run.setMethod(m);
        run.setTopicId(topicId);
        int items = 0;
        try {
            items += questionService.findAll(topicId, null).size();
        } catch (Exception ignored) { }
        try {
            items += summaryService.findAll(topicId).size();
        } catch (Exception ignored) { }
        run.setTotalItems(items);
        return runRepository.save(run);
    }

    public List<StudyRun> findAllRuns() {
        return runRepository.findAllByOrderByStartedAtDesc();
    }

    public StudyRun findRun(Long id) {
        return runRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("StudyRun not found: " + id));
    }

    @Transactional
    public StudyRun advance(Long runId) {
        StudyRun run = findRun(runId);
        if (run.getStatus() != StudyRun.Status.RUNNING) return run;
        List<StudyMethodStep> steps = findSteps(run.getMethod().getId());
        if (steps.isEmpty()) return run;
        // move item pointer; if exhausted move to next step
        int total = run.getTotalItems() <= 0 ? 1 : run.getTotalItems();
        run.setCurrentItemIndex(run.getCurrentItemIndex() + 1);
        if (run.getCurrentItemIndex() >= total) {
            run.setCurrentItemIndex(0);
            run.setCurrentStepIndex(run.getCurrentStepIndex() + 1);
            if (run.getCurrentStepIndex() >= steps.size()) {
                run.setStatus(StudyRun.Status.COMPLETED);
                run.setFinishedAt(java.time.LocalDateTime.now());
            }
        }
        return runRepository.save(run);
    }

    @Transactional
    public StudyRun complete(Long runId) {
        StudyRun run = findRun(runId);
        run.setStatus(StudyRun.Status.COMPLETED);
        run.setFinishedAt(java.time.LocalDateTime.now());
        return runRepository.save(run);
    }

    @Transactional
    public StudyRun pause(Long runId) {
        StudyRun run = findRun(runId);
        run.setStatus(StudyRun.Status.PAUSED);
        return runRepository.save(run);
    }
}
