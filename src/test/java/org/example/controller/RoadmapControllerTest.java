package org.example.controller;

import org.example.dto.RoadmapGraph;
import org.example.dto.RoadmapPath;
import org.example.dto.RoadmapProgress;
import org.example.entity.Roadmap;
import org.example.service.RoadmapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoadmapController.class)
class RoadmapControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RoadmapService service;

    @MockBean
    private org.example.service.LinkCurationService linkCurationService;

    @MockBean
    private org.example.service.RoadmapCurationService roadmapCurationService;

    private RoadmapGraph.Node node() {
        return new RoadmapGraph.Node(1L, 2L, "HTTP", "desc", "TOPIC", 1, 1, 4.0,
                "TODO", null, 9L, 7L, "https://docs", null);
    }

    @Test
    void list_shouldReturnOk() throws Exception {
        when(service.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/roadmaps")).andExpect(status().isOk());
    }

    @Test
    void graph_shouldReturnOk() throws Exception {
        when(service.getGraph("backend"))
                .thenReturn(new RoadmapGraph(1L, "backend", "Backend", "d", "BACKEND", List.of(node())));
        mockMvc.perform(get("/api/roadmaps/backend")).andExpect(status().isOk());
    }

    @Test
    void next_shouldReturnNoContentWhenNone() throws Exception {
        when(service.nextRecommended("backend")).thenReturn(null);
        mockMvc.perform(get("/api/roadmaps/backend/next")).andExpect(status().isNoContent());
    }

    @Test
    void next_shouldReturnNode() throws Exception {
        when(service.nextRecommended("backend")).thenReturn(node());
        mockMvc.perform(get("/api/roadmaps/backend/next")).andExpect(status().isOk());
    }

    @Test
    void progress_shouldReturnOk() throws Exception {
        when(service.progress("backend"))
                .thenReturn(new RoadmapProgress("backend", "Backend", 1, 0, 0, 0, List.of()));
        mockMvc.perform(get("/api/roadmaps/backend/progress")).andExpect(status().isOk());
    }

    @Test
    void create_shouldReturnOk() throws Exception {
        when(service.createNode(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(node());
        mockMvc.perform(post("/api/roadmaps/backend/nodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"HTTP","kind":"TOPIC","orderIndex":1,"hoursEstimated":4,
                                 "summaryId":9,"docsUrl":"https://docs"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatus_shouldReturnOk() throws Exception {
        when(service.updateNodeStatus(anyLong(), any())).thenReturn(node());
        mockMvc.perform(put("/api/roadmaps/nodes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"DONE"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(service).deleteNode(anyLong());
        mockMvc.perform(delete("/api/roadmaps/nodes/1")).andExpect(status().isNoContent());
    }

    @Test
    void invalidStatus_shouldReturnBadRequest() throws Exception {
        when(service.updateNodeStatus(anyLong(), any())).thenThrow(new IllegalArgumentException("invalid"));
        mockMvc.perform(put("/api/roadmaps/nodes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"X"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateStatus_gateBlocksDone_shouldReturnBadRequest() throws Exception {
        when(service.updateNodeStatus(anyLong(), any())).thenThrow(
                new IllegalArgumentException("No em preparacao; nao e possivel concluir sem conteudo real"));
        mockMvc.perform(put("/api/roadmaps/nodes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"DONE"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void path_shouldReturnOk() throws Exception {
        when(service.path(any(), any())).thenReturn(new RoadmapPath("backend", "Backend", 1L, 2L, List.of()));
        mockMvc.perform(get("/api/roadmaps/backend/path").param("currentNodeId", "1"))
                .andExpect(status().isOk());
    }
}