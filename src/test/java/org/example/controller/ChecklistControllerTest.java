package org.example.controller;

import org.example.entity.ChecklistItem;
import org.example.service.ChecklistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChecklistController.class)
class ChecklistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChecklistService service;

    @Test
    void list_shouldReturnOk() throws Exception {
        when(service.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/checklist"))
                .andExpect(status().isOk());
    }

    @Test
    void create_shouldReturnCreatedItem() throws Exception {
        ChecklistItem item = new ChecklistItem();
        item.setLabel("Task");
        item.setTrigger(true);
        when(service.create(anyString(), anyBoolean())).thenReturn(item);

        mockMvc.perform(post("/api/checklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Task","trigger":true}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void toggle_shouldReturnOk() throws Exception {
        ChecklistItem item = new ChecklistItem();
        item.setLabel("Task");
        when(service.toggle(anyLong())).thenReturn(item);

        mockMvc.perform(put("/api/checklist/1/toggle"))
                .andExpect(status().isOk());
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(service).delete(anyLong());

        mockMvc.perform(delete("/api/checklist/1"))
                .andExpect(status().isNoContent());
    }
}
