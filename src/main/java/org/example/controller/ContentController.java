package org.example.controller;

import org.example.dto.ContentCoverage;
import org.example.dto.NodeCoverage;
import org.example.dto.SummaryCompleteness;
import org.example.entity.Summary;
import org.example.service.ContentCoverageService;
import org.example.service.ContentEnrichmentService;
import org.example.service.NodeContentCatalogService;
import org.example.service.NodeTopicReconcileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    private final ContentCoverageService coverageService;
    private final ContentEnrichmentService enrichmentService;
    private final NodeTopicReconcileService reconcileService;
    private final NodeContentCatalogService catalogService;

    public ContentController(ContentCoverageService coverageService,
                             ContentEnrichmentService enrichmentService,
                             NodeTopicReconcileService reconcileService,
                             NodeContentCatalogService catalogService) {
        this.coverageService = coverageService;
        this.enrichmentService = enrichmentService;
        this.reconcileService = reconcileService;
        this.catalogService = catalogService;
    }

    @GetMapping("/coverage")
    public ResponseEntity<List<ContentCoverage>> coverage() {
        List<ContentCoverage> data = coverageService.coverage();
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @GetMapping("/coverage/nodes")
    public ResponseEntity<List<NodeCoverage>> nodeCoverage(
            @RequestParam(name = "slug", required = false) String slug) {
        List<NodeCoverage> data = (slug == null || slug.isBlank())
                ? coverageService.nodeCoverage()
                : coverageService.nodeCoverageByRoadmap(slug);
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @GetMapping("/coverage/nodes/report")
    public ResponseEntity<List<Map<String, Object>>> nodeCoverageReport() {
        List<Map<String, Object>> data = coverageService.nodeCoverageReport();
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @PostMapping("/coverage/fill")
    public ResponseEntity<Map<String, Object>> fillCoverage(
            @RequestParam(name = "slug", required = false) String slug) {
        return ResponseEntity.ok(coverageService.fillNodeCoverage(slug));
    }

    @GetMapping("/gaps")
    public ResponseEntity<List<ContentCoverage>> gaps(@RequestParam(name = "limit", defaultValue = "3") int limit) {
        List<ContentCoverage> data = coverageService.topGaps(limit);
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @GetMapping("/completeness")
    public ResponseEntity<List<SummaryCompleteness>> completeness() {
        List<SummaryCompleteness> data = coverageService.summaryCompleteness();
        return ResponseEntity.ok(data == null ? List.of() : data);
    }

    @PostMapping("/enrich")
    public ResponseEntity<Map<String, Object>> enrichAll(
            @RequestParam(name = "force", defaultValue = "false") boolean force) {
        int count = enrichmentService.enrichAll(force);
        return ResponseEntity.ok(Map.of("status", "ok", "enriched", count, "force", force));
    }

    @PostMapping("/enrich/{summaryId}")
    public ResponseEntity<Summary> enrichOne(@PathVariable("summaryId") Long summaryId,
                                            @RequestParam(name = "force", defaultValue = "false") boolean force) {
        Summary s = enrichmentService.enrichSummary(summaryId, force);
        return ResponseEntity.ok(s);
    }

    /** Reconciliação nao destrutiva M3 (idempotente). */
    @PostMapping("/reconcile-node-topics")
    public ResponseEntity<Map<String, Object>> reconcileNodeTopics() {
        return ResponseEntity.ok(reconcileService.reconcile());
    }

    /** Aplica o catalogo versionado de nos M2 (idempotente; slug opcional). */
    @PostMapping("/seed-node-catalog")
    public ResponseEntity<Map<String, Object>> seedNodeCatalog(
            @RequestParam(name = "slug", required = false) String slug) {
        return ResponseEntity.ok(catalogService.seedAll(slug));
    }

    @PostMapping("/enrich/topic/{topicId}")
    public ResponseEntity<Map<String, Object>> enrichTopic(@PathVariable("topicId") Long topicId,
                                                          @RequestParam(name = "force", defaultValue = "false") boolean force) {
        int count = enrichmentService.enrichTopic(topicId, force);
        return ResponseEntity.ok(Map.of("status", "ok", "enriched", count, "force", force));
    }
}
