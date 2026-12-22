package org.example.service;

import org.example.dto.NodeCoverage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ContentCoverageFillIntegrationTest {

    @Autowired
    private ContentCoverageService coverageService;

    @Test
    void fillNodeCoverage_isIdempotentAndNeverMarksGenericAsReady() {
        List<NodeCoverage> before = coverageService.nodeCoverage();
        assertFalse(before.isEmpty(), "deve existir ao menos um no de roadmap");

        Map<String, Object> first = coverageService.fillNodeCoverage();
        List<NodeCoverage> after = coverageService.nodeCoverage();
        assertEquals(after.size(), first.get("nodesTotal"));

        // Nenhum no sem conteudo real pode ser classificado como pronto (Etapa L1).
        for (NodeCoverage coverage : after) {
            if (coverage.isReady()) {
                assertTrue(coverage.summaryComplete(), "no pronto exige resumo real: " + coverage.nodeTitle());
                assertTrue(coverage.missing().isEmpty(), () -> "no pronto com lacunas: " + coverage.nodeTitle());
            } else {
                assertFalse(coverage.complete(), "placeholder nao pode marcar no como completo: " + coverage.nodeTitle());
                assertFalse(coverage.missing().isEmpty(), () -> "no em preparacao deve listar lacunas: " + coverage.nodeTitle());
            }
        }
        long ready = after.stream().filter(NodeCoverage::isReady).count();
        long generic = after.stream().filter(c -> ContentReadiness.STATUS_GENERIC.equals(c.contentStatus())).count();
        long empty = after.stream().filter(c -> ContentReadiness.STATUS_EMPTY.equals(c.contentStatus())).count();
        assertEquals(after.size(), ready + generic + empty);
        assertEquals(ready, ((Number) first.get("nodesComplete")).intValue());
        assertEquals(generic, ((Number) first.get("nodesGeneric")).intValue());
        assertEquals(empty, ((Number) first.get("nodesEmpty")).intValue());

        Map<String, Object> second = coverageService.fillNodeCoverage();
        assertEquals(0, ((Number) second.get("summariesCreated")).intValue());
        assertEquals(0, ((Number) second.get("questionsCreated")).intValue());
        assertEquals(0, ((Number) second.get("flashcardsCreated")).intValue());
        assertEquals(0, ((Number) second.get("exercisesCreated")).intValue());
        assertEquals(first.get("nodesComplete"), second.get("nodesComplete"));
    }
}
