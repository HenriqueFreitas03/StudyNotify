package org.example.controller;

import org.example.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmailConfigController.class)
class EmailConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Test
    void getConfig_shouldReturnOk() throws Exception {
        when(notificationService.isEmailEnabled()).thenReturn(false);
        when(notificationService.getEmailTo()).thenReturn("a@b.com");

        mockMvc.perform(get("/api/email-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.email").value("a@b.com"));
    }

    @Test
    void toggle_shouldReturnOk() throws Exception {
        when(notificationService.isEmailEnabled()).thenReturn(true);
        when(notificationService.getEmailTo()).thenReturn("a@b.com");

        mockMvc.perform(post("/api/email-config/toggle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
    }
}
