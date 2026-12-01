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

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ContentController.class)
class ContentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ContentCoverageService service;

    @MockBean
    private ContentEnrichmentService enrichmentService;

    @Test
    void coverage_shouldReturnOk() throws Exception {
        when(service.coverage()).thenReturn(List.of());
        mockMvc.perform(get("/api/content/coverage"))
                .andExpect(status().isOk());
    }

    @Test
    void gaps_shouldReturnOk() throws Exception {
        when(service.topGaps(anyInt())).thenReturn(List.of());
        mockMvc.perform(get("/api/content/gaps"))
                .andExpect(status().isOk());
    }
}