package org.example.controller;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapPath;
import org.example.dto.RoadmapProgress;
import org.example.entity.Roadmap;
import org.example.service.LinkCurationService;
import org.example.service.RoadmapCurationService;
import org.example.service.RoadmapService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapController {

    private final RoadmapService service;
    private final LinkCurationService linkCurationService;
    private final RoadmapCurationService roadmapCurationService;

    public RoadmapController(RoadmapService service, LinkCurationService linkCurationService,
                             RoadmapCurationService roadmapCurationService) {
        this.service = service;
        this.linkCurationService = linkCurationService;
        this.roadmapCurationService = roadmapCurationService;
    }

    @GetMapping
    public List<Roadmap> list() {
        return service.findAll();
    }

    @GetMapping("/{slug}")
    public RoadmapGraph graph(@PathVariable("slug") String slug) {
        return service.getGraph(slug);
    }

    @GetMapping("/{slug}/next")
    public ResponseEntity<RoadmapGraph.Node> next(@PathVariable("slug") String slug) {
        RoadmapGraph.Node node = service.nextRecommended(slug);
        if (node == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(node);
    }

    @GetMapping("/{slug}/progress")
    public RoadmapProgress progress(@PathVariable("slug") String slug) {
        return service.progress(slug);
    }

    @GetMapping("/{slug}/path")
    public RoadmapPath path(@PathVariable("slug") String slug,
                            @RequestParam(name = "currentNodeId", required = false) Long currentNodeId) {
        return service.path(slug, currentNodeId);
    }

    /**
     * Curadoria: verifica links oficiais (docsUrl) dos nos. Nao altera dados.
     */
    @GetMapping("/links/check")
    public Map<String, Object> checkLinks() {
        return linkCurationService.checkAll();
    }

    @PostMapping("/{slug}/curate")
    public Map<String, Object> curate(@PathVariable("slug") String slug) {
        return roadmapCurationService.curateMissingSummaries(slug);
    }

    /** Curadoria de todas as trilhas (K2). */
    @PostMapping("/curate-all")
    public Map<String, Object> curateAll() {
        return roadmapCurationService.curateAll();
    }

    @PostMapping("/{slug}/nodes")
    public RoadmapGraph.Node create(@PathVariable("slug") String slug,
                                    @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        return service.createNode(
                slug,
                str(b.get("title")),
                str(b.get("description")),
                b.get("kind") == null ? null : String.valueOf(b.get("kind")),
                parseInt(b.get("orderIndex")),
                parseDouble(b.get("hoursEstimated")),
                parseLong(b.get("parentId")),
                parseLong(b.get("prerequisiteId")),
                parseLong(b.get("summaryId")),
                b.get("docsUrl") == null ? null : String.valueOf(b.get("docsUrl"))
        );
    }

    @PutMapping("/nodes/{id}/status")
    public RoadmapGraph.Node updateStatus(@PathVariable("id") Long id,
                                          @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> b = body == null ? Map.of() : body;
        String status = b.get("status") == null ? null : String.valueOf(b.get("status"));
        return service.updateNodeStatus(id, status);
    }

    @DeleteMapping("/nodes/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.deleteNode(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("status", "error", "error", e.getMessage()));
    }

    private static String str(Object obj) {
        return obj == null ? "" : String.valueOf(obj);
    }

    private static Long parseLong(Object obj) {
        if (obj == null) return null;
        try { return Long.parseLong(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    private static Integer parseInt(Object obj) {
        if (obj == null) return null;
        try { return Integer.parseInt(String.valueOf(obj)); } catch (NumberFormatException e) { return null; }
    }

    private static Double parseDouble(Object obj) {
        if (obj == null) return null;
        try {
            double value = Double.parseDouble(String.valueOf(obj));
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}