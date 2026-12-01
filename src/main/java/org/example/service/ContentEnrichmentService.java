package org.example.service;

import org.example.entity.Summary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContentEnrichmentService {

    public static final String MARKER = "<!-- ccs:v1 -->";

    private final SummaryService summaryService;
    private final ContentTemplateProvider templateProvider;

    public ContentEnrichmentService(SummaryService summaryService, ContentTemplateProvider templateProvider) {
        this.summaryService = summaryService;
        this.templateProvider = templateProvider;
    }

    @Transactional
    public Summary enrichSummary(Long summaryId, boolean force) {
        Summary s = summaryService.findById(summaryId);
        String content = s.getContent() == null ? "" : s.getContent();
        String topicName = s.getTopic() == null ? "Geral" : s.getTopic().getName();

        if (!force && content.contains(MARKER)) {
            return s;
        }
        if (force) {
            content = content.replace(MARKER, "").trim();
        }

        List<String> missing = ContentCoverageService.missingSections(content);
        if (missing.isEmpty() && !force) {
            if (!content.contains(MARKER)) {
                String stamped = content + "\n\n" + MARKER + "\n";
                return summaryService.update(s.getId(), null, stamped, null, false);
            }
            return s;
        }

        StringBuilder sb = new StringBuilder(content.trim());
        if (!sb.isEmpty()) sb.append("\n\n");
        for (String section : missing) {
            sb.append("## ").append(section).append("\n\n");
            sb.append(templateProvider.sectionText(topicName, section)).append("\n\n");
        }
        sb.append(MARKER).append("\n");
        return summaryService.update(s.getId(), null, sb.toString(), null, false);
    }

    @Transactional
    public int enrichTopic(Long topicId) {
        int count = 0;
        for (Summary s : nullSafe(summaryService.findAll(topicId))) {
            String before = s.getContent();
            Summary updated = enrichSummary(s.getId(), false);
            if (updated != null && !java.util.Objects.equals(before, updated.getContent())) count++;
        }
        return count;
    }

    @Transactional
    public int enrichAll() {
        int count = 0;
        for (Summary s : nullSafe(summaryService.findAll())) {
            String before = s.getContent();
            Summary updated = enrichSummary(s.getId(), false);
            if (updated != null && !java.util.Objects.equals(before, updated.getContent())) count++;
        }
        return count;
    }

    public boolean isComplete(String content) {
        int sections = ContentCoverageService.countSections(content);
        List<String> missing = ContentCoverageService.missingSections(content);
        String c = content == null ? "" : content;
        return sections >= 7 || (c.length() >= 1500 && missing.size() <= 4);
    }

    private static List<Summary> nullSafe(List<Summary> list) {
        return list == null ? List.of() : list;
    }
}