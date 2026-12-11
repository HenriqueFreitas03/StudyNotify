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
    void fillNodeCoverage_reachesFullCoverageAndIsIdempotent() {
        List<NodeCoverage> before = coverageService.nodeCoverage();
        assertFalse(before.isEmpty(), "deve existir ao menos um no de roadmap");

        Map<String, Object> first = coverageService.fillNodeCoverage();
        List<NodeCoverage> after = coverageService.nodeCoverage();
        assertEquals(after.size(), first.get("nodesTotal"));

        for (NodeCoverage coverage : after) {
            assertTrue(coverage.complete(),
                    () -> "no incompleto apos fill: " + coverage.nodeTitle() + " -> " + coverage.missing());
        }
        assertEquals(after.size(), ((Number) first.get("nodesComplete")).intValue());

        Map<String, Object> second = coverageService.fillNodeCoverage();
        assertEquals(0, ((Number) second.get("summariesCreated")).intValue());
        assertEquals(0, ((Number) second.get("questionsCreated")).intValue());
        assertEquals(0, ((Number) second.get("flashcardsCreated")).intValue());
        assertEquals(0, ((Number) second.get("exercisesCreated")).intValue());
    }
}
