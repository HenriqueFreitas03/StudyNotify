package org.example.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

@Configuration
@EnableConfigurationProperties(EmailProperties.class)
public class MailConfig {

    @Bean
    public Map<String, JavaMailSender> namedMailSenders(EmailProperties properties) {
        Map<String, JavaMailSender> senders = new HashMap<>();
        properties.getProviders().forEach((name, smtp) -> {
            JavaMailSenderImpl sender = new JavaMailSenderImpl();
            sender.setHost(smtp.getHost());
            sender.setPort(smtp.getPort());
            sender.setUsername(smtp.getUsername());
            sender.setPassword(smtp.getPassword());
            Properties props = sender.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            senders.put(name, sender);
        });
        return senders;
    }
}