package org.example.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record EmailRequest(
        @NotBlank @Email String to,
        @NotBlank String subject,
        String text,
        String htmlContent,
        String templateName,
        Map<String, Object> variables
) {
}