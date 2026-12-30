package org.example.service;

import org.example.dto.NodeCoverage;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Anti-repoluicao e seed idempotente do catalogo de nos (Etapas M1/M2/M4).
 */
@SpringBootTest
class NodeCatalogSeedIntegrationTest {

    @Autowired private NodeContentCatalogService catalogService;
    @Autowired private ContentCoverageService coverageService;
    @Autowired private TopicService topicService;
    @Autowired private QuestionService questionService;
    @Autowired private FlashcardService flashcardService;
    @Autowired private ExerciseService exerciseService;
    @Autowired private SummaryService summaryService;
    @Autowired private CuratedContentSeedService curatedContentSeedService;
    @Autowired private StudyContentSeedService studyContentSeedService;
    @Autowired private ComprehensiveContentSeedService comprehensiveContentSeedService;
    @Autowired private ContentEnrichmentService enrichmentService;
    @Autowired private QuestionRepository questionRepository;

    @Test
    void macroSeedersAndEnrichmentAreNoOpsOnNodeSpecificTopic() {
        Topic nodeTopic = topicService.ensureTopic("No Especifico Anti Poluicao Teste",
                "Topico sintetico para verificar bloqueio de repoluicao macro", null);

        int curated = curatedContentSeedService.seedTopic(nodeTopic);
        studyContentSeedService.seedTopic(nodeTopic);
        comprehensiveContentSeedService.seedTopic(nodeTopic);

        assertEquals(0, curated, "CuratedContentSeedService nao pode semear macro em topico de no");
        assertTrue(questionService.findAll(nodeTopic.getId(), null).isEmpty());
        assertTrue(flashcardService.findAll(nodeTopic.getId()).isEmpty());
        assertTrue(exerciseService.findAll(nodeTopic.getId(), null).isEmpty());
        assertTrue(summaryService.findAll(nodeTopic.getId()).stream()
                .noneMatch(s -> s.getTitle() != null && s.getTitle().startsWith("Guia de estudo - ")));
    }

    @Test
    void catalogSeedIsIdempotentAndNeverPollutesNodeTopicsWithMacroSignatures() {
        Map<String, Object> first = catalogService.seedAll();
        Map<String, Object> second = catalogService.seedAll();

        assertEquals(0, ((Number) second.get("questionsCreated")).intValue(), "2o seed nao duplica questoes");
        assertEquals(0, ((Number) second.get("flashcardsCreated")).intValue(), "2o seed nao duplica flashcards");
        assertEquals(0, ((Number) second.get("exercisesCreated")).intValue(), "2o seed nao duplica exercicios");
        assertEquals(0, ((Number) second.get("summariesUpdated")).intValue(), "2o seed nao reescreve resumos");
        assertEquals(first.get("nodes"), second.get("nodes"));

        // fillNodeCoverage aciona somente o catalogo, sem plantar macro nem GENERIC.
        coverageService.fillNodeCoverage();

        for (var cov : coverageService.nodeCoverage()) {
            assertFalse(MacroSeedSignatures.matchesText(cov.nodeTitle()), "titulo de no nao pode ser macro");
        }
        for (Topic topic : topicService.findAll()) {
            if (MacroTopics.isMacroName(topic.getName())) continue;
            for (var q : questionRepository.findByTopicId(topic.getId())) {
                assertFalse(MacroSeedSignatures.matchesQuestion(q),
                        "Questao macro repoluida em topico de no: " + topic.getName() + " -> " + q.getText());
            }
        }
    }

    @Test
    void readyCoverageMatchesCatalogWhenCompleteAndLegacyRoadmapStaysNotReady() {
        int packs = catalogService.packCount();
        if (packs < 40) return; // validacao completa so quando os 5 lotes M2 estiverem presentes
        Map<String, Object> first = catalogService.seedAll();
        assertEquals(40, ((Number) first.get("nodes")).intValue());
        assertEquals(0, ((Number) first.get("withoutPack")).intValue());

        List<NodeCoverage> nodes = coverageService.nodeCoverage();
        List<NodeCoverage> topicNodes = nodes.stream()
                .filter(c -> !"roadmap-geral".equalsIgnoreCase(c.roadmapSlug()))
                .toList();
        assertEquals(40, topicNodes.size());
        assertEquals(40, topicNodes.stream().filter(NodeCoverage::isReady).count(),
                () -> "Nos nao prontos: " + topicNodes.stream().filter(c -> !c.isReady())
                        .map(c -> c.nodeTitle() + "(" + c.contentStatus() + ":" + c.missing() + ")").toList());
        assertTrue(nodes.stream()
                .filter(c -> "roadmap-geral".equalsIgnoreCase(c.roadmapSlug()))
                .noneMatch(NodeCoverage::isReady), "16 nos legados permanecem em preparacao");
    }
}
