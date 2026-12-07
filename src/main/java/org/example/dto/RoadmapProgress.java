package org.example.dto;

import java.util.List;

public record RoadmapProgress(
        String slug,
        String title,
        int totalNodes,
        int doneNodes,
        int inProgressNodes,
        double percent,
        List<Section> sections
) {
    public record Section(
            Long id,
            String title,
            int totalNodes,
            int doneNodes,
            int inProgressNodes,
            double percent
    ) {
    }
}