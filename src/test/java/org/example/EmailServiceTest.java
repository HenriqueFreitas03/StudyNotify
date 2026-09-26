package org.example;

import org.example.service.EmailService;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@SpringBootTest
class EmailServiceTest {

    @Autowired
    private EmailService emailService;

    @MockBean
    private JavaMailSender mailSender;

    @Test
    void sendEmail() {
        emailService.sendEmail("test@example.com", "Test Subject", "Test Body");
        Awaitility.await().atMost(5, TimeUnit.SECONDS).untilAsserted(() ->
                verify(mailSender).send(any(SimpleMailMessage.class)));
    }
}