package org.example.controller;

import org.example.entity.StudyMethod;
import org.example.service.StudyMethodService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudyRunController.class)
class ApiExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudyMethodService methodService;

    @Test
    void malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/study-runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void invalidNumericField_returns400() throws Exception {
        when(methodService.findAllMethods()).thenReturn(List.<StudyMethod>of());

        mockMvc.perform(post("/api/study-runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"methodId\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("methodId inválido"));
    }
}
