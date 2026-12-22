package org.example.controller;

import org.example.entity.StudyGoal;
import org.example.service.StudyGoalService;
import org.example.service.StudyPlanService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/study-plan")
public class StudyPlanController {

    private static final Logger log = LoggerFactory.getLogger(StudyPlanController.class);

    private final StudyPlanService planService;
    private final StudyGoalService goalService;

    public StudyPlanController(StudyPlanService planService, StudyGoalService goalService) {
        this.planService = planService;
        this.goalService = goalService;
    }

    @GetMapping("/today")
    public java.util.Map<String, Object> today(@RequestParam(name = "slug", required = false) String slug) {
        try {
            java.util.Map<String, Object> result = planService.today(slug);
            return result == null ? fallback(slug, "empty result") : result;
        } catch (Throwable e) {
            log.error("Erro em /api/study-plan/today (slug={}): {}", slug, e.getMessage(), e);
            return fallback(slug, e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage()));
        }
    }

    private static java.util.Map<String, Object> fallback(String slug, String error) {
        java.util.LinkedHashMap<String, Object> fb = new java.util.LinkedHashMap<>();
        String safeSlug = (slug == null || slug.isBlank()) ? "backend" : slug.trim();
        fb.put("roadmapSlug", safeSlug);
        java.util.LinkedHashMap<String, Object> goal = new java.util.LinkedHashMap<>();
        goal.put("roadmapSlug", safeSlug); goal.put("dailyMinutes", 60); goal.put("weeklyHours", 5);
        goal.put("weeklyNodes", 5); goal.put("dailyPages", 6); goal.put("dailyQuestions", 10); goal.put("dailyExercises", 1);
        fb.put("goal", goal);
        java.util.LinkedHashMap<String, Object> plan = new java.util.LinkedHashMap<>();
        plan.put("status", "PLANNED"); plan.put("percent", 0.0); plan.put("doneTasks", 0); plan.put("totalTasks", 0);
        fb.put("plan", plan);
        fb.put("tasks", java.util.Collections.emptyList());
        java.util.LinkedHashMap<String, Object> prog = new java.util.LinkedHashMap<>();
        prog.put("done", 0); prog.put("target", 0); prog.put("percent", 0.0);
        fb.put("planProgress", prog);
        fb.put("progress", null);
        fb.put("nextNode", null);
        java.util.LinkedHashMap<String, Object> summary = new java.util.LinkedHashMap<>();
        summary.put("id", null); summary.put("title", "Sem conteudo");
        summary.put("content", "Nao foi possivel gerar o plano agora. Tente atualizar.");
        summary.put("sourceUrl", null); summary.put("docsUrl", null); summary.put("topicId", null);
        summary.put("currentPage", 0); summary.put("totalPages", 0);
        fb.put("summary", summary);
        fb.put("questions", java.util.Collections.emptyList());
        fb.put("flashcards", java.util.Collections.emptyList());
        fb.put("exercises", java.util.Collections.emptyList());
        java.util.LinkedHashMap<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("streakDays", 0); stats.put("focusMinutesToday", 0); stats.put("focusMinutesWeek", 0); stats.put("focusMinutesTotal", 0);
        fb.put("stats", stats);
        fb.put("error", error);
        return fb;
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh(
            @RequestParam(name = "planId", required = false) Long planId,
            @RequestParam(name = "slug", required = false) String slug,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Long effectivePlanId = planId != null ? planId : parseLong(b.get("planId"));
        if (effectivePlanId != null) {
            return planService.refresh(effectivePlanId);
        }
        String effectiveSlug = slug != null ? slug : asString(b.get("slug"));
        planService.refreshToday();
        return planService.today(effectiveSlug);
    }

    @PostMapping("/tasks/{id}/progress")
    public Map<String, Object> taskProgress(@PathVariable("id") Long id,
                                            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Integer delta = parseInt(b.get("delta"));
        return planService.adjustTaskProgress(id, delta == null ? 1 : delta);
    }

    @PostMapping("/finish-day")
    public Map<String, Object> finishDay(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return planService.finishDay(asString(b.get("slug")));
    }

    @PostMapping("/continue")
    public Map<String, Object> continueDay(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return planService.continueDay(asString(b.get("slug")));
    }

    @PostMapping("/select-node")
    public Map<String, Object> selectNode(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return planService.selectNode(asString(b.get("slug")), parseLong(b.get("nodeId")));
    }

    @GetMapping("/roadmaps")
    public java.util.List<Map<String, Object>> roadmaps() {
        return planService.roadmapOptions();
    }

    @GetMapping("/goal")
    public StudyGoal goal() {
        return goalService.get();
    }

    @PutMapping("/goal")
    public StudyGoal updateGoal(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return goalService.update(
                b.get("roadmapSlug") == null ? null : String.valueOf(b.get("roadmapSlug")),
                parseInt(b.get("dailyMinutes")),
                parseInt(b.get("weeklyHours")),
                parseInt(b.get("weeklyNodes")),
                parseInt(b.get("dailyPages")),
                parseInt(b.get("dailyQuestions")),
                parseInt(b.get("dailyExercises")));
    }

    private static Integer parseInt(Object obj) {
        if (obj == null) return null;
        try { return Integer.parseInt(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    private static String asString(Object obj) {
        return obj == null ? null : String.valueOf(obj);
    }
}
