package org.example.controller;

import org.example.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService service;

    @Test
    void stream_shouldReturnOk() throws Exception {
        mockMvc.perform(get("/api/notifications/stream"))
                .andExpect(status().isOk());
    }

    @Test
    void dismiss_shouldReturnOk() throws Exception {
        mockMvc.perform(post("/api/notifications/dismiss"))
                .andExpect(status().isOk());
        verify(service).dismissActive();
    }
}
