package org.example.controller;

import org.example.entity.StudyGoal;
import org.example.service.StudyGoalService;
import org.example.service.StudyPlanService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/study-plan")
public class StudyPlanController {

    private final StudyPlanService planService;
    private final StudyGoalService goalService;

    public StudyPlanController(StudyPlanService planService, StudyGoalService goalService) {
        this.planService = planService;
        this.goalService = goalService;
    }

    @GetMapping("/today")
    public Map<String, Object> today(@RequestParam(name = "slug", required = false) String slug) {
        return planService.today(slug);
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
                parseInt(b.get("weeklyNodes")));
    }

    private static Integer parseInt(Object obj) {
        if (obj == null) return null;
        try { return Integer.parseInt(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
