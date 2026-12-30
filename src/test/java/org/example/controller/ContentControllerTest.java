package org.example.controller;

import org.example.dto.ContentCoverage;
import org.example.service.ContentCoverageService;
import org.example.service.ContentEnrichmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ContentController.class)
class ContentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ContentCoverageService service;

    @MockBean
    private ContentEnrichmentService enrichmentService;

    @MockBean
    private org.example.service.NodeTopicReconcileService reconcileService;

    @MockBean
    private org.example.service.NodeContentCatalogService catalogService;

    @Test
    void coverage_shouldReturnOk() throws Exception {
        when(service.coverage()).thenReturn(List.of());
        mockMvc.perform(get("/api/content/coverage"))
                .andExpect(status().isOk());
    }

    @Test
    void nodeCoverage_shouldReturnOk() throws Exception {
        when(service.nodeCoverage()).thenReturn(List.of());
        mockMvc.perform(get("/api/content/coverage/nodes"))
                .andExpect(status().isOk());
    }

    @Test
    void fillCoverage_shouldReturnOk() throws Exception {
        when(service.fillNodeCoverage(org.mockito.ArgumentMatchers.nullable(String.class)))
                .thenReturn(java.util.Map.of("status", "ok", "nodesTotal", 0, "slug", "all"));
        mockMvc.perform(post("/api/content/coverage/fill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.slug").value("all"));
    }

    @Test
    void fillCoverage_withSlug_shouldPassSlug() throws Exception {
        when(service.fillNodeCoverage("backend"))
                .thenReturn(java.util.Map.of("status", "ok", "slug", "backend"));
        mockMvc.perform(post("/api/content/coverage/fill").param("slug", "backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("backend"));
    }

    @Test
    void nodeCoverageReport_shouldReturnOk() throws Exception {
        when(service.nodeCoverageReport()).thenReturn(List.of());
        mockMvc.perform(get("/api/content/coverage/nodes/report"))
                .andExpect(status().isOk());
    }

    @Test
    void nodeCoverage_withSlug_shouldUseFilteredService() throws Exception {
        when(service.nodeCoverageByRoadmap("backend")).thenReturn(List.of());
        mockMvc.perform(get("/api/content/coverage/nodes").param("slug", "backend"))
                .andExpect(status().isOk());
    }

    @Test
    void gaps_shouldReturnOk() throws Exception {
        when(service.topGaps(anyInt())).thenReturn(List.of());
        mockMvc.perform(get("/api/content/gaps"))
                .andExpect(status().isOk());
    }

    @Test
    void completeness_shouldReturnOk() throws Exception {
        when(service.summaryCompleteness()).thenReturn(List.of());
        mockMvc.perform(get("/api/content/completeness"))
                .andExpect(status().isOk());
    }

    @Test
    void enrichAll_shouldReturnEnrichedCount() throws Exception {
        when(enrichmentService.enrichAll(anyBoolean())).thenReturn(3);
        mockMvc.perform(post("/api/content/enrich"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.enriched").value(3));
    }

    @Test
    void enrichAll_withForce_shouldReturnForceFlag() throws Exception {
        when(enrichmentService.enrichAll(true)).thenReturn(1);
        mockMvc.perform(post("/api/content/enrich").param("force", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.force").value(true));
    }

    @Test
    void enrichOne_shouldReturnOk() throws Exception {
        when(enrichmentService.enrichSummary(anyLong(), anyBoolean())).thenReturn(null);
        mockMvc.perform(post("/api/content/enrich/1"))
                .andExpect(status().isOk());
    }
}