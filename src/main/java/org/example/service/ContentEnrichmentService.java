package org.example.service;

import org.example.entity.Summary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class ContentEnrichmentService {

    public static final String MARKER = "<!-- ccs:v1 -->";
    public static final String COMPREHENSIVE_PREFIX = "Conteudo Abrangente - ";
    private static final String SUB_SUMMARY_HINT = "Versao completa em";

    private final SummaryService summaryService;
    private final ContentTemplateProvider templateProvider;

    public ContentEnrichmentService(SummaryService summaryService, ContentTemplateProvider templateProvider) {
        this.summaryService = summaryService;
        this.templateProvider = templateProvider;
    }

    @Transactional
    public Summary enrichSummary(Long summaryId, boolean force) {
        Summary s = summaryService.findById(summaryId);
        String original = s.getContent() == null ? "" : s.getContent();
        String topicName = s.getTopic() == null ? "Geral" : s.getTopic().getName();

        // Etapa M1: topicos de no nao tem curadoria CCS macro; enriquecimento e no-op.
        if (!MacroTopics.isMacroName(topicName)) {
            return s;
        }

        boolean marked = original.contains(MARKER);
        String content = marked ? original.replace(MARKER, "").trim() : original;

        // Fase C: acrescenta apenas secoes que ainda nao possuem cabecalho "## ",
        // mantendo o texto original como sub-resumo e usando conteudo curado por topico.
        List<String> missing = ContentCoverageService.missingSectionHeaders(content);
        String link = content.contains(SUB_SUMMARY_HINT) ? null : subSummaryLink(s, topicName);

        if (!force && marked && missing.isEmpty() && link == null) {
            return s;
        }

        StringBuilder sb = new StringBuilder(content.trim());
        if (link != null) {
            if (!sb.isEmpty()) sb.append("\n\n");
            sb.append(link);
        }
        for (String section : missing) {
            if (!sb.isEmpty()) sb.append("\n\n");
            sb.append("## ").append(section).append("\n\n");
            sb.append(templateProvider.sectionText(topicName, section));
        }
        if (!sb.isEmpty()) sb.append("\n\n");
        sb.append(MARKER).append("\n");

        String enriched = sb.toString();
        if (!force && enriched.equals(original)) {
            return s;
        }
        return summaryService.update(s.getId(), null, enriched, null, false);
    }

    private String subSummaryLink(Summary s, String topicName) {
        if (s.getTopic() == null || s.getTopic().getId() == null) return null;
        if (s.getTitle() != null && s.getTitle().startsWith(COMPREHENSIVE_PREFIX)) return null;

        String target = COMPREHENSIVE_PREFIX + topicName;
        if (!summaryService.existsByTopicIdAndTitle(s.getTopic().getId(), target)) return null;

        String title = s.getTitle() == null ? "resumo" : s.getTitle();
        return "> Sub-resumo de \"" + title + "\". " + SUB_SUMMARY_HINT + " \"" + target + "\".";
    }

    @Transactional
    public int enrichTopic(Long topicId) {
        return enrichTopic(topicId, false);
    }

    @Transactional
    public int enrichTopic(Long topicId, boolean force) {
        int count = 0;
        for (Summary s : nullSafe(summaryService.findAll(topicId))) {
            String before = s.getContent();
            Summary updated = enrichSummary(s.getId(), force);
            if (updated != null && !Objects.equals(before, updated.getContent())) count++;
        }
        return count;
    }

    @Transactional
    public int enrichAll() {
        return enrichAll(false);
    }

    @Transactional
    public int enrichAll(boolean force) {
        int count = 0;
        for (Summary s : nullSafe(summaryService.findAll())) {
            String before = s.getContent();
            Summary updated = enrichSummary(s.getId(), force);
            if (updated != null && !Objects.equals(before, updated.getContent())) count++;
        }
        return count;
    }

    public boolean isComplete(String content) {
        return ContentCoverageService.isComplete(content);
    }

    private static List<Summary> nullSafe(List<Summary> list) {
        return list == null ? List.of() : list;
    }
}
