package org.example.controller;

import org.example.entity.Question;
import org.example.service.QuestionService;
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

@WebMvcTest(QuestionController.class)
class QuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private QuestionService service;

    @Test
    void list_shouldReturnOk() throws Exception {
        when(service.findAll(any(), any())).thenReturn(List.of());
        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isOk());
    }

    @Test
    void create_shouldReturnOk() throws Exception {
        Question q = new Question();
        q.setText("Q");
        when(service.create(any(), any(), any(int.class), any(), any(), any(), any(), any(), any(), any())).thenReturn(q);

        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"Q","options":["a","b"],"correctAnswer":0}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void get_shouldReturnOk() throws Exception {
        Question q = new Question();
        q.setText("Q");
        when(service.findById(anyLong())).thenReturn(q);

        mockMvc.perform(get("/api/questions/1"))
                .andExpect(status().isOk());
    }

    @Test
    void answer_shouldReturnOk() throws Exception {
        Question q = new Question();
        q.setText("Q");
        q.setCorrectAnswer(0);
        when(service.answer(anyLong(), any(int.class))).thenReturn(new org.example.entity.QuestionAttempt());
        when(service.findById(anyLong())).thenReturn(q);

        mockMvc.perform(post("/api/questions/1/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chosen":0}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(service).delete(anyLong());

        mockMvc.perform(delete("/api/questions/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void quiz_shouldReturnOk() throws Exception {
        when(service.quiz(any(), any(), any(boolean.class), any())).thenReturn(List.of());
        mockMvc.perform(get("/api/questions/quiz"))
                .andExpect(status().isOk());
    }

    @Test
    void wrong_shouldReturnOk() throws Exception {
        when(service.wrongQuestions()).thenReturn(List.of());
        mockMvc.perform(get("/api/questions/wrong"))
                .andExpect(status().isOk());
    }
}
