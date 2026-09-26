package org.example.config;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MailSenderRegistry {

    private final JavaMailSender defaultSender;
    private final Map<String, JavaMailSender> namedSenders;

    public MailSenderRegistry(JavaMailSender defaultSender, Map<String, JavaMailSender> namedSenders) {
        this.defaultSender = defaultSender;
        this.namedSenders = namedSenders == null ? Map.of() : namedSenders;
    }

    public JavaMailSender getSender(String provider) {
        if (provider == null || provider.isBlank() || "default".equalsIgnoreCase(provider)) {
            return defaultSender;
        }
        return namedSenders.getOrDefault(provider, defaultSender);
    }
}