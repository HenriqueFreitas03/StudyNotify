package org.example.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ContentTemplateProvider {

    private static final Map<String, String> GENERIC = Map.of(
            "Visao geral", "Visao geral do tema %s: conceitos fundamentais, motivacao e onde aplicar no dia a dia.",
            "Conceitos-chave", "Principais conceitos, definicoes e terminologia essencial de %s.",
            "Funcionamento interno", "Como %s funciona internamente: fluxos, estruturas e mecanismos relevantes.",
            "Exemplo pratico", "Exemplo pratico minimo de %s (codigo, SQL ou configuracao) para consolidar o aprendizado.",
            "Boas praticas", "Boas praticas recomendadas ao trabalhar com %s em projetos reais.",
            "Erros comuns", "Erros comuns e trade-offs ao usar %s; como evita-los.",
            "Pontos-chave de revisao", "Checklist de revisao para %s: o que voce deve saber de cor.",
            "Referencias", "Referencias oficiais e materiais de aprofundamento sobre %s."
    );

    public String sectionText(String topicName, String section) {
        String topic = (topicName == null || topicName.isBlank()) ? "o tema" : topicName.trim();
        String template = GENERIC.getOrDefault(section, "Conteudo sobre %s.");
        return String.format(template, topic);
    }

    public List<String> sections() {
        return ContentCoverageService.CCS_SECTIONS;
    }
}
