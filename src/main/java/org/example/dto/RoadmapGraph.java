package org.example.dto;

import java.util.List;

public record RoadmapGraph(
        Long id,
        String slug,
        String title,
        String description,
        String area,
        List<Node> nodes
) {
    public record Node(
            Long id,
            Long parentId,
            String title,
            String description,
            String kind,
            int orderIndex,
            int level,
            double hoursEstimated,
            String status,
            Long prerequisiteId,
            Long summaryId,
            Long topicId,
            String docsUrl,
            String completedAt
    ) {
    }
}