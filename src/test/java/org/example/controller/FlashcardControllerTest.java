package org.example.controller;

import org.example.entity.Flashcard;
import org.example.service.FlashcardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FlashcardController.class)
class FlashcardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlashcardService service;

    @Test
    void list_shouldReturnOk() throws Exception {
        when(service.findAll(any())).thenReturn(List.of());
        mockMvc.perform(get("/api/flashcards"))
                .andExpect(status().isOk());
    }

    @Test
    void list_withTopicId_shouldReturnOk() throws Exception {
        when(service.findAll(any())).thenReturn(List.of());
        mockMvc.perform(get("/api/flashcards").param("topicId", "1"))
                .andExpect(status().isOk());
    }

    @Test
    void create_shouldReturnOk() throws Exception {
        Flashcard f = new Flashcard();
        f.setFront("F");
        when(service.create(any(), any(), any(), any(), any())).thenReturn(f);

        mockMvc.perform(post("/api/flashcards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"front":"F","back":"B"}
                                """))
                .andExpect(status().isOk());
    }
}
