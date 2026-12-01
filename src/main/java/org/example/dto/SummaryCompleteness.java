package org.example.dto;

import java.util.List;

public record SummaryCompleteness(
        Long id,
        Long topicId,
        String topicName,
        String title,
        int sections,
        int charCount,
        boolean complete,
        List<String> missingSections
) {
}

