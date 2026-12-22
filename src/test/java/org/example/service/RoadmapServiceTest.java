package org.example.service;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapProgress;
import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoadmapServiceTest {

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private RoadmapNodeRepository nodeRepository;

    @Mock
    private SummaryService summaryService;
    @Mock
    private ContentCoverageService coverageService;

    @InjectMocks
    private RoadmapService service;

    private Roadmap roadmap;
    private RoadmapNode section;
    private RoadmapNode doneTopic;
    private RoadmapNode nextTopic;
    private RoadmapNode inProgressTopic;

    @BeforeEach
    void setUp() {
        roadmap = new Roadmap();
        roadmap.setId(1L);
        roadmap.setSlug("backend");
        roadmap.setTitle("Backend");
        roadmap.setArea("BACKEND");

        section = node(10L, "Fundamentos", RoadmapService.KIND_SECTION, 0, 0, "TODO", null);
        doneTopic = node(11L, "HTTP", RoadmapService.KIND_TOPIC, 1, 1, RoadmapService.STATUS_DONE, section);
        nextTopic = node(12L, "Git", RoadmapService.KIND_TOPIC, 2, 1, RoadmapService.STATUS_TODO, section);
        nextTopic.setPrerequisite(doneTopic);
        Summary summary = new Summary();
        summary.setId(100L);
        nextTopic.setSummary(summary);
        nextTopic.setDocsUrl("https://git-scm.com/book/en/v2");
        inProgressTopic = node(13L, "Java", RoadmapService.KIND_TOPIC, 3, 1, RoadmapService.STATUS_IN_PROGRESS, section);
        inProgressTopic.setPrerequisite(nextTopic);
    }

    private RoadmapNode node(Long id, String title, String kind, int order, int level,
                             String status, RoadmapNode parent) {
        RoadmapNode n = new RoadmapNode();
        n.setId(id);
        n.setRoadmap(roadmap);
        n.setTitle(title);
        n.setKind(kind);
        n.setOrderIndex(order);
        n.setLevel(level);
        n.setStatus(status);
        n.setParent(parent);
        return n;
    }

    private void stubGraph() {
        when(roadmapRepository.findBySlugIgnoreCase("backend")).thenReturn(Optional.of(roadmap));
        when(nodeRepository.findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(1L))
                .thenReturn(List.of(section, doneTopic, nextTopic, inProgressTopic));
    }

    @Test
    void findAll_delegates() {
        when(roadmapRepository.findAllByOrderByAreaAscTitleAsc()).thenReturn(List.of(roadmap));
        assertEquals(1, service.findAll().size());
    }

    @Test
    void findBySlug_missing_throws() {
        when(roadmapRepository.findBySlugIgnoreCase("x")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.findBySlug("x"));
    }

    @Test
    void getGraph_mapsNodesAndLinks() {
        stubGraph();
        RoadmapGraph graph = service.getGraph("backend");
        assertEquals("backend", graph.slug());
        assertEquals(4, graph.nodes().size());
        RoadmapGraph.Node node = graph.nodes().stream().filter(n -> n.id().equals(12L)).findFirst().orElseThrow();
        assertEquals(10L, node.parentId());
        assertEquals(100L, node.summaryId());
        assertEquals("https://git-scm.com/book/en/v2", node.docsUrl());
        assertEquals(11L, node.prerequisiteId());
    }

    @Test
    void nextRecommended_skipsDoneAndRespectsPrerequisite() {
        stubGraph();
        RoadmapGraph.Node next = service.nextRecommended("backend");
        assertNotNull(next);
        assertEquals(12L, next.id());
    }

    @Test
    void nextRecommended_returnsNullWhenAllDone() {
        doneTopic.setStatus(RoadmapService.STATUS_DONE);
        nextTopic.setStatus(RoadmapService.STATUS_DONE);
        inProgressTopic.setStatus(RoadmapService.STATUS_DONE);
        stubGraph();
        assertNull(service.nextRecommended("backend"));
    }

    @Test
    void progress_computesTotalsAndSections() {
        stubGraph();
        RoadmapProgress progress = service.progress("backend");
        assertEquals(3, progress.totalNodes());
        assertEquals(1, progress.doneNodes());
        assertEquals(1, progress.inProgressNodes());
        assertEquals(33.33, progress.percent());
        assertEquals(1, progress.sections().size());
        assertEquals(3, progress.sections().get(0).totalNodes());
    }

    @Test
    void updateNodeStatus_setsCompletedAtForDone() {
        when(nodeRepository.findById(12L)).thenReturn(Optional.of(nextTopic));
        when(coverageService.coverageOf(nextTopic)).thenReturn(readyCoverage(12L));
        when(nodeRepository.save(any(RoadmapNode.class))).thenAnswer(i -> i.getArgument(0));

        RoadmapGraph.Node updated = service.updateNodeStatus(12L, "done");

        assertEquals(RoadmapService.STATUS_DONE, updated.status());
        assertNotNull(updated.completedAt());

        when(nodeRepository.findById(12L)).thenReturn(Optional.of(nextTopic));
        RoadmapGraph.Node reopened = service.updateNodeStatus(12L, "TODO");
        assertNull(reopened.completedAt());
    }

    @Test
    void updateNodeStatus_blocksDoneWhenContentIsGeneric() {
        when(nodeRepository.findById(12L)).thenReturn(Optional.of(nextTopic));
        when(coverageService.coverageOf(nextTopic)).thenReturn(new org.example.dto.NodeCoverage(
                12L, "backend", nextTopic.getTitle(), null, null, null, false,
                8, 5, 2, "https://docs", true, false,
                List.of("resumo CCS real"), ContentReadiness.STATUS_GENERIC, 0, 0, 0));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.updateNodeStatus(12L, "DONE"));
        assertTrue(error.getMessage().contains("em preparacao"));
    }

    private org.example.dto.NodeCoverage readyCoverage(Long id) {
        return new org.example.dto.NodeCoverage(id, "backend", "topico", null, null, null, true,
                8, 5, 2, "https://docs", true, true, List.of(),
                ContentReadiness.STATUS_READY, 8, 5, 2);
    }

    @Test
    void updateNodeStatus_invalid_throws() {
        when(nodeRepository.findById(12L)).thenReturn(Optional.of(nextTopic));
        assertThrows(IllegalArgumentException.class, () -> service.updateNodeStatus(12L, "wrong"));
    }

    @Test
    void createNode_blankTitle_throws() {
        when(roadmapRepository.findBySlugIgnoreCase("backend")).thenReturn(Optional.of(roadmap));
        assertThrows(IllegalArgumentException.class, () -> service.createNode(
                "backend", "  ", "d", "TOPIC", null, null, null, null, null, null));
    }

    @Test
    void createNode_defaultsLevelAndOrder() {
        when(roadmapRepository.findBySlugIgnoreCase("backend")).thenReturn(Optional.of(roadmap));
        when(nodeRepository.countByRoadmap_Id(1L)).thenReturn(7L);
        when(nodeRepository.save(any(RoadmapNode.class))).thenAnswer(i -> i.getArgument(0));

        RoadmapGraph.Node created = service.createNode(
                "backend", "Novo topico", "desc", "topic", null, 2.0, null, null, null, "https://docs");

        assertEquals(1, created.level());
        assertEquals(7, created.orderIndex());
        assertEquals("TOPIC", created.kind());
        assertEquals("https://docs", created.docsUrl());
    }

    @Test
    void deleteNode_withDependents_throws() {
        when(nodeRepository.findById(10L)).thenReturn(Optional.of(section));
        when(nodeRepository.findByRoadmap_IdOrderByLevelAscOrderIndexAscIdAsc(1L))
                .thenReturn(List.of(section, doneTopic, nextTopic, inProgressTopic));
        assertThrows(IllegalArgumentException.class, () -> service.deleteNode(10L));
    }

    @Test
    void normalizeStatus_variants() {
        assertEquals(RoadmapService.STATUS_IN_PROGRESS, RoadmapService.normalizeStatus("in-progress"));
        assertThrows(IllegalArgumentException.class, () -> RoadmapService.normalizeStatus("x"));
    }
}