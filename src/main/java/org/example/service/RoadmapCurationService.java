package org.example.service;

import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoadmapCurationService {

    private final RoadmapRepository roadmapRepository;
    private final RoadmapNodeRepository nodeRepository;
    private final SummaryRepository summaryRepository;
    private final SummaryService summaryService;
    private final ContentEnrichmentService enrichmentService;

    public RoadmapCurationService(RoadmapRepository roadmapRepository,
                                  RoadmapNodeRepository nodeRepository,
                                  SummaryRepository summaryRepository,
                                  SummaryService summaryService,
                                  ContentEnrichmentService enrichmentService) {
        this.roadmapRepository = roadmapRepository;
        this.nodeRepository = nodeRepository;
        this.summaryRepository = summaryRepository;
        this.summaryService = summaryService;
        this.enrichmentService = enrichmentService;
    }

    /**
     * Garante que todo TOPIC tenha summary e docsUrl fallback (quando existir no summary).
     * Idempotente; nao sobrescreve conteudo existente.
     */
    @Transactional
    public Map<String, Object> curateMissingSummaries(String slug) {
        Roadmap roadmap = roadmapRepository.findBySlugIgnoreCase(slug)
                .orElseThrow(() -> new IllegalArgumentException("Roadmap not found: " + slug));
        List<RoadmapNode> nodes = nodeRepository.findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(roadmap.getId());
        int linked = 0;
        int created = 0;
        int enriched = 0;
        for (RoadmapNode node : nodes) {
            if (!RoadmapService.KIND_TOPIC.equals(node.getKind())) continue;
            Summary summary = node.getSummary();
            if (summary == null) {
                summary = summaryRepository.findFirstByTitleIgnoreCase(node.getTitle()).orElse(null);
                if (summary == null) {
                    summary = new Summary();
                    summary.setTitle(node.getTitle());
                    summary.setContent("## Visao geral\n\n" + (node.getDescription() == null ? "" : node.getDescription())
                            + "\n\n<!-- ccs:v1 -->\n");
                    summary.setSourceUrl(node.getDocsUrl());
                    summary.setProcessingStatus("REVIEWED");
                    summary = summaryRepository.save(summary);
                    created++;
                }
                node.setSummary(summary);
                linked++;
            }
            if ((node.getDocsUrl() == null || node.getDocsUrl().isBlank())
                    && node.getSummary() != null && node.getSummary().getSourceUrl() != null
                    && !node.getSummary().getSourceUrl().isBlank()) {
                node.setDocsUrl(node.getSummary().getSourceUrl());
            }
            // auto-enrich summary content when thin
            Summary s = node.getSummary();
            if (s != null) {
                String content = s.getContent();
                if (content == null || content.length() < 120 || !content.contains("<!-- ccs:v1 -->")) {
                    try {
                        enrichmentService.enrichSummary(s.getId(), false);
                        enriched++;
                    } catch (Exception ignored) {
                        // best effort
                    }
                }
            }
            nodeRepository.save(node);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("slug", slug);
        r.put("linked", linked);
        r.put("created", created);
        r.put("enriched", enriched);
        return r;
    }
}
