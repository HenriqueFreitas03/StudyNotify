package org.example.controller;

import org.example.entity.ReadingProgress;
import org.example.service.ReadingProgressService;
import org.example.service.StudyPlanService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reading-progress")
public class ReadingProgressController {

    private final ReadingProgressService readingProgressService;
    private final StudyPlanService planService;

    public ReadingProgressController(ReadingProgressService readingProgressService, StudyPlanService planService) {
        this.readingProgressService = readingProgressService;
        this.planService = planService;
    }

    @GetMapping
    public java.util.List<Map<String, Object>> list() {
        return readingProgressService.findAll().stream().map(ReadingProgressController::toMap).toList();
    }

    @GetMapping("/{summaryId}")
    public Map<String, Object> get(@PathVariable("summaryId") Long summaryId) {
        return toMap(readingProgressService.progress(summaryId));
    }

    @PostMapping("/{summaryId}")
    public Map<String, Object> page(@PathVariable("summaryId") Long summaryId,
                                    @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        Integer page = parseInt(b.get("page"));
        ReadingProgress rp = readingProgressService.page(summaryId, page == null ? 0 : page);
        try { planService.refreshToday(); } catch (Exception ignored) { }
        return toMap(rp);
    }

    @PostMapping("/{summaryId}/complete")
    public Map<String, Object> complete(@PathVariable("summaryId") Long summaryId) {
        ReadingProgress rp = readingProgressService.complete(summaryId);
        try { planService.refreshToday(); } catch (Exception ignored) { }
        return toMap(rp);
    }

    private static Map<String, Object> toMap(ReadingProgress rp) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summaryId", rp.getSummaryId());
        m.put("currentPage", rp.getCurrentPage());
        m.put("totalPages", rp.getTotalPages());
        m.put("status", rp.getStatus());
        m.put("done", ReadingProgress.STATUS_DONE.equals(rp.getStatus()));
        double percent = rp.getTotalPages() <= 0 ? 0.0
                : Math.round(Math.min(100.0, rp.getCurrentPage() * 100.0 / rp.getTotalPages()) * 100.0) / 100.0;
        m.put("percent", percent);
        return m;
    }

    private static Integer parseInt(Object obj) {
        if (obj == null) return null;
        try { return Integer.parseInt(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }
}
