package org.example.controller;

import org.example.entity.Topic;
import org.example.service.TopicService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TopicController.class)
class TopicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TopicService service;

    @Test
    void list_shouldReturnOk() throws Exception {
        when(service.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/api/topics"))
                .andExpect(status().isOk());
    }

    @Test
    void create_shouldReturnOk() throws Exception {
        Topic topic = new Topic();
        topic.setName("Java");
        when(service.create(anyString(), any(), any())).thenReturn(topic);

        mockMvc.perform(post("/api/topics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Java","description":"desc","color":"#fff"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void get_shouldReturnOk() throws Exception {
        Topic topic = new Topic();
        topic.setName("Java");
        when(service.findById(anyLong())).thenReturn(topic);

        mockMvc.perform(get("/api/topics/1"))
                .andExpect(status().isOk());
    }

    @Test
    void update_shouldReturnOk() throws Exception {
        Topic topic = new Topic();
        topic.setName("Java");
        when(service.update(anyLong(), any(), any(), any())).thenReturn(topic);

        mockMvc.perform(put("/api/topics/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Java"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(service).delete(anyLong());

        mockMvc.perform(delete("/api/topics/1"))
                .andExpect(status().isNoContent());
    }
}
