package org.example.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Service
public class LlmService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${studynotify.llm.enabled:false}")
    private boolean enabled;

    @Value("${studynotify.llm.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${studynotify.llm.model:llama3.1:8b}")
    private String model;

    public boolean isEnabled() {
        return enabled;
    }

    public String generate(String prompt) {
        if (!enabled) {
            return "LLM desativado. Ative studynotify.llm.enabled=true e rode Ollama/LM Studio.";
        }
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/generate"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                return "Erro LLM (HTTP " + response.statusCode() + "): " + response.body();
            }
            JsonNode json = objectMapper.readTree(response.body());
            return json.has("response") ? json.get("response").asText() : response.body();
        } catch (Exception e) {
            return "Erro ao chamar LLM: " + e.getMessage();
        }
    }

    public String summarize(String text) {
        return generate("Resuma em portugues, de forma didatica e concisa, o texto abaixo:\n\n" + text);
    }

    public String generateQuestions(String text) {
        return generate("Gere 5 questoes de multipla escolha (com alternativas A-D, resposta correta e explicacao curta) em portugues sobre o texto abaixo:\n\n" + text);
    }

    public String ask(String question, String context) {
        if (!enabled) {
            return "LLM desativado. Ative studynotify.llm.enabled=true e rode Ollama/LM Studio.";
        }
        String q = question == null ? "" : question.trim();
        String ctx = context == null ? "" : context.trim();
        String prompt = "Voce e um assistente de estudos. Responda duvidas especificas com base apenas no contexto local fornecido. " +
                "Se o contexto for insuficiente, diga isso claramente. Responda em portugues, de forma didatica e concisa.\n\n" +
                "Contexto local:\n" + ctx + "\n\nPergunta:\n" + q;
        return generate(prompt);
    }
}