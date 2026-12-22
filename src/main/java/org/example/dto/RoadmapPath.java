package org.example.dto;

import java.util.List;

/** Caminho visual de uma trilha: ordem, estados e prontidao de conteudo (Etapa L3). */
public record RoadmapPath(
        String slug,
        String title,
        Long currentNodeId,
        Long nextNodeId,
        List<Item> nodes
) {
    public record Item(
            Long id,
            String title,
            String sectionTitle,
            int orderIndex,
            String status,
            Long prerequisiteId,
            String contentStatus,
            List<String> contentMissing,
            String state,
            boolean eligible
    ) {
    }
}
