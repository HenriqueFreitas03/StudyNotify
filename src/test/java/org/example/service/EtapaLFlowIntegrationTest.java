package org.example.service;

import org.example.dto.NodeCoverage;
import org.example.dto.RoadmapPath;
import org.example.entity.RoadmapNode;
import org.example.entity.StudyPlan;
import org.example.entity.StudyPlanTask;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.StudyPlanRepository;
import org.example.repository.StudyPlanTaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Validacao de ponta a ponta da Etapa L: prontidao, avanco no mesmo dia e mapa visual. */
@SpringBootTest
@Transactional
class EtapaLFlowIntegrationTest {

    @Autowired
    private RoadmapService roadmapService;
    @Autowired
    private StudyPlanService planService;
    @Autowired
    private ContentCoverageService coverageService;
    @Autowired
    private QuestionService questionService;
    @Autowired
    private FlashcardService flashcardService;
    @Autowired
    private ExerciseService exerciseService;
    @Autowired
    private SummaryService summaryService;
    @Autowired
    private RoadmapNodeRepository nodeRepository;
    @Autowired
    private StudyPlanRepository planRepository;
    @Autowired
    private StudyPlanTaskRepository taskRepository;

    @Test
    void path_reportsStatesAndBlocksManualCompletionWithoutRealContent() {
        RoadmapPath path = roadmapService.path("backend", null);
        assertNotNull(path);
        assertFalse(path.nodes().isEmpty());

        for (RoadmapPath.Item item : path.nodes()) {
            assertTrue(List.of("READY", "GENERIC", "EMPTY").contains(item.contentStatus()));
            if ("READY".equals(item.contentStatus())) {
                assertTrue(item.contentMissing().isEmpty(), () -> "no pronto com lacunas: " + item.title());
            } else {
                assertFalse(item.contentMissing().isEmpty(), () -> "no em preparacao sem lacunas: " + item.title());
                assertThrows(IllegalArgumentException.class,
                        () -> roadmapService.updateNodeStatus(item.id(), "DONE"),
                        () -> "conclusao manual deveria ser bloqueada: " + item.title());
            }
        }

        // O proximo passo sugerido e o primeiro no elegivel com conteudo real.
        if (path.nextNodeId() != null) {
            RoadmapPath.Item next = path.nodes().stream()
                    .filter(i -> i.id().equals(path.nextNodeId())).findFirst().orElseThrow();
            assertEquals("READY", next.contentStatus());
            assertTrue(next.eligible());
            assertTrue(List.of("NEXT", "CURRENT").contains(next.state()));
        }
    }

    @Test
    void today_finishDayAndContinueRespectDayFlow() {
        Map<String, Object> payload = planService.today("backend");
        assertTrue(payload.containsKey("roadmapPath"));
        assertTrue(payload.containsKey("dayStatus"));
        assertTrue(payload.containsKey("completedToday"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) payload.get("tasks");
        assertFalse(tasks.isEmpty());
        assertTrue(tasks.stream().anyMatch(t -> t.containsKey("nodeId")));

        Map<String, Object> finished = planService.finishDay("backend");
        assertEquals("FINISHED", finished.get("dayStatus"));

        RoadmapPath path = roadmapService.path("backend", null);
        if (path.nextNodeId() != null) {
            Map<String, Object> continued = planService.continueDay("backend");
            assertNotEquals("FINISHED", continued.get("dayStatus"));
        }
    }

    @Test
    void completingNodeAdvancesToNextReadyNodeOnSameDayAndPreservesHistory() {
        RoadmapPath path = roadmapService.path("backend", null);
        assertTrue(path.nodes().size() >= 2, "a trilha de teste precisa de ao menos dois nos");
        RoadmapPath.Item first = path.nodes().get(0);
        RoadmapPath.Item second = path.nodes().get(1);
        // Libera pre-requisitos em cadeia para validar o avanco entre dois nos prontos.
        for (Long id : List.of(first.id(), second.id())) {
            RoadmapNode n = nodeRepository.findById(id).orElseThrow();
            n.setPrerequisite(null);
            nodeRepository.save(n);
        }
        makeReady(first.id(), "A");
        makeReady(second.id(), "B");
        assertEquals(first.id(), roadmapService.path("backend", null).nextNodeId());

        Map<String, Object> today = planService.today("backend");
        Long planId = ((Number) ((Map<?, ?>) today.get("plan")).get("id")).longValue();

        RoadmapNode node = nodeRepository.findById(first.id()).orElseThrow();
        node.setStatus(RoadmapService.STATUS_DONE);
        node.setCompletedAt(java.time.LocalDateTime.now());
        nodeRepository.save(node);

        planService.refreshToday();

        StudyPlan plan = planRepository.findById(planId).orElseThrow();
        assertEquals(LocalDate.now(), plan.getPlanDate());
        assertEquals(second.id(), plan.getNodeId(), "o plano do mesmo dia deve avancar ao proximo no pronto");
        assertNotNull(plan.getUpdatedAt());

        List<StudyPlanTask> allTasks = taskRepository.findByPlan_IdOrderByOrderIndexAscIdAsc(planId);
        assertTrue(allTasks.stream().anyMatch(t -> first.id().equals(t.getNodeId())),
                "as tarefas do no anterior devem permanecer no historico do dia");
        assertTrue(allTasks.stream().anyMatch(t -> second.id().equals(t.getNodeId())),
                "o novo no deve ter suas proprias tarefas no mesmo dia");
    }

    /** Adiciona itens curados suficientes para que um no de teste atinja prontidao real. */
    private void makeReady(Long nodeId, String tag) {
        RoadmapNode node = nodeRepository.findById(nodeId).orElseThrow();
        NodeCoverage cov = coverageService.coverageOf(node);
        Long topicId = cov.topicId();
        assertNotNull(topicId, "no de teste precisa ter topico: " + node.getTitle());
        List<String> curated = List.of("curado", "seed");
        for (int i = 0; i < 8; i++) {
            questionService.create("Questao real " + tag + " " + i + " de " + node.getTitle(),
                    List.of("Correta", "Incorreta A", "Incorreta B", "Incorreta C"), 0,
                    "Explicacao real.", "curadoria", "MEDIUM", curated, null, null, topicId);
        }
        for (int i = 0; i < 5; i++) {
            flashcardService.create("Frente real " + tag + " " + i,
                    "Resposta real.", "MEDIUM", curated, topicId);
        }
        for (int i = 0; i < 2; i++) {
            exerciseService.create("Exercicio real " + tag + " " + i, "Descricao.",
                    "// TODO", "Solucao.", "MEDIUM", "curadoria", curated, topicId);
        }
        // O gate M1 exige resumo CCS substancial e especifico do no (nao esqueleto, nao macro).
        if (cov.summaryId() != null) {
            summaryService.update(cov.summaryId(), null, substantiveSummary(node.getTitle(), tag), null, false);
        }
        assertTrue(coverageService.coverageOf(node).isReady(), "no deveria ficar pronto: " + node.getTitle());
    }

    private String substantiveSummary(String title, String tag) {
        String filler = " Analise especifica de " + title + " (" + tag + ") com criterios verificaveis, "
                + "exemplo observavel, limites de aplicacao e consequencia pratica quando ignorado em producao.";
        StringBuilder sb = new StringBuilder();
        String[] headers = org.example.service.ContentCoverageService.CCS_SECTIONS.toArray(new String[0]);
        for (int i = 0; i < headers.length; i++) {
            if (sb.length() > 0) sb.append("\n\n");
            sb.append("## ").append(headers[i]).append("\n\n")
                    .append("Secao ").append(i).append(" de ").append(title).append(" (").append(tag).append(").")
                    .append(filler).append(filler);
        }
        return sb.append("\n\n<!-- node-pack:v1 -->\n").toString();
    }
}
