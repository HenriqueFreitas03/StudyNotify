package org.example.service;

import org.example.entity.RoadmapNode;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Import({RoadmapSeedService.class, TopicService.class})
class RoadmapSeedServiceIntegrationTest {

    @Autowired
    private RoadmapRepository roadmapRepository;

    @Autowired
    private RoadmapNodeRepository nodeRepository;

    @Autowired
    private SummaryRepository summaryRepository;

    @Autowired
    private RoadmapSeedService service;

    @Test
    void seed_persistsFiveRoadmapsAndLinksEveryTopicToSummary() {
        assertEquals(5, roadmapRepository.count());
        assertEquals(56, nodeRepository.count());
        assertEquals(40, summaryRepository.count());

        List<RoadmapNode> topics = nodeRepository.findAll().stream()
                .filter(n -> RoadmapService.KIND_TOPIC.equals(n.getKind()))
                .toList();
        assertEquals(40, topics.size());
        assertTrue(topics.stream().allMatch(t -> t.getSummary() != null), "todo topico deve ter summary");
        assertTrue(topics.stream().allMatch(t -> t.getDocsUrl() != null && !t.getDocsUrl().isBlank()),
                "todo topico deve ter docsUrl");
        assertNotNull(topics.get(0).getRoadmap().getSlug());
    }

    @Test
    void seed_isIdempotent() {
        long roadmaps = roadmapRepository.count();
        long nodes = nodeRepository.count();
        long summaries = summaryRepository.count();

        service.seedAll();

        assertEquals(roadmaps, roadmapRepository.count());
        assertEquals(nodes, nodeRepository.count());
        assertEquals(summaries, summaryRepository.count());
    }
}