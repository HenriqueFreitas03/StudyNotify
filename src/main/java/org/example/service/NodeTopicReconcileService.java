package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.example.repository.FlashcardRepository;
import org.example.repository.QuestionRepository;
import org.example.repository.SummaryRepository;
import org.example.repository.TopicRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reconciliação não destrutiva (Etapa M3): reaponta itens plantados por alias macro
 * em tópicos de nó para o tópico macro de origem, ou os destaca ({@code topic=null})
 * quando haveria colisão de constraint única. Nenhuma linha é apagada; tentativas,
 * conclusões de exercício e SRS de flashcards permanecem intactos.
 *
 * <p>Executada uma vez no boot (após {@link TopicService#seed()}), antes do seeder
 * do catálogo de nós, e disponível via endpoint manual idempotente.</p>
 */
@Service
@DependsOn({"topicService", "roadmapSeedService"})
public class NodeTopicReconcileService {

    private static final Logger log = LoggerFactory.getLogger(NodeTopicReconcileService.class);

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final FlashcardRepository flashcardRepository;
    private final ExerciseRepository exerciseRepository;
    private final SummaryRepository summaryRepository;

    public NodeTopicReconcileService(TopicRepository topicRepository,
                                     QuestionRepository questionRepository,
                                     FlashcardRepository flashcardRepository,
                                     ExerciseRepository exerciseRepository,
                                     SummaryRepository summaryRepository) {
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
        this.flashcardRepository = flashcardRepository;
        this.exerciseRepository = exerciseRepository;
        this.summaryRepository = summaryRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(1)
    public void reconcileOnStartup() {
        try {
            Map<String, Object> report = reconcile();
            int changes = totalChanges(report);
            log.info("Reconciliacao M3: topicosVerificados={}, mudancas={}, detalhes={}",
                    report.get("scannedTopics"), changes, report);
        } catch (Exception e) {
            log.warn("Falha na reconciliacao M3 no startup: {}", e.getMessage(), e);
        }
    }

    @Transactional
    public Map<String, Object> reconcile() {
        List<Topic> allTopics = nullSafe(topicRepository.findAll());
        Map<String, Topic> macroByName = new LinkedHashMap<>();
        Set<Long> macroIds = new HashSet<>();
        for (Topic t : allTopics) {
            String canonical = MacroTopics.exactMacroName(t.getName());
            if (canonical != null) {
                macroByName.putIfAbsent(canonical, t);
                macroIds.add(t.getId());
            }
        }

        // Pré-carrega os textos normalizados já existentes em cada tópico macro (evita unique violation).
        Map<Long, Set<String>> questionTextsByTopic = new HashMap<>();
        Map<Long, Set<String>> cardFrontsByTopic = new HashMap<>();
        for (Topic macro : macroByName.values()) {
            Set<String> qTexts = new HashSet<>();
            for (Question q : nullSafe(questionRepository.findByTopicId(macro.getId()))) {
                qTexts.add(ContentReadiness.normalize(q.getText()));
            }
            questionTextsByTopic.put(macro.getId(), qTexts);
            Set<String> fFronts = new HashSet<>();
            for (Flashcard f : nullSafe(flashcardRepository.findByTopicId(macro.getId()))) {
                fFronts.add(ContentReadiness.normalize(f.getFront()));
            }
            cardFrontsByTopic.put(macro.getId(), fFronts);
        }

        int scanned = 0;
        int movedQ = 0, detachedQ = 0, movedF = 0, detachedF = 0, movedE = 0, detachedE = 0;
        int auxiliarySummaries = 0;

        for (Topic topic : allTopics) {
            if (topic == null || topic.getId() == null || topic.getName() == null) continue;
            // Nunca tocar nos 12 tópicos macro (inclusive o compartilhado "Testes automatizados").
            if (macroIds.contains(topic.getId()) || MacroTopics.isMacroName(topic.getName())) continue;
            scanned++;
            Long topicId = topic.getId();

            for (Question q : nullSafe(questionRepository.findByTopicId(topicId))) {
                if (!isMacroPlanted(q.getText(), q.getTags())) continue;
                Topic target = macroByName.get(MacroSeedSignatures.macroSourceOf(q.getText()));
                String key = ContentReadiness.normalize(q.getText());
                if (target != null && questionTextsByTopic.get(target.getId()).add(key)) {
                    q.setTopic(target);
                    questionRepository.save(q);
                    movedQ++;
                } else {
                    q.setTopic(null);
                    questionRepository.save(q);
                    detachedQ++;
                }
            }

            for (Flashcard f : nullSafe(flashcardRepository.findByTopicId(topicId))) {
                if (!isMacroPlanted(f.getFront(), f.getTags())) continue;
                Topic target = macroByName.get(MacroSeedSignatures.macroSourceOf(f.getFront()));
                String key = ContentReadiness.normalize(f.getFront());
                if (target != null && cardFrontsByTopic.get(target.getId()).add(key)) {
                    f.setTopic(target);
                    flashcardRepository.save(f);
                    movedF++;
                } else {
                    f.setTopic(null);
                    flashcardRepository.save(f);
                    detachedF++;
                }
            }

            for (Exercise e : nullSafe(exerciseRepository.findByTopicId(topicId))) {
                if (!isMacroPlanted(e.getTitle(), e.getTags())) continue;
                Topic target = macroByName.get(MacroSeedSignatures.macroSourceOf(e.getTitle()));
                if (target != null) {
                    e.setTopic(target);
                    exerciseRepository.save(e);
                    movedE++;
                } else {
                    e.setTopic(null);
                    exerciseRepository.save(e);
                    detachedE++;
                }
            }

            for (Summary s : nullSafe(summaryRepository.findByTopicId(topicId))) {
                if (MacroSeedSignatures.isAuxiliarySummaryTitle(s.getTitle())) auxiliarySummaries++;
            }
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", "ok");
        report.put("scannedTopics", scanned);
        report.put("skippedMacroTopics", macroByName.size());
        report.put("movedQuestions", movedQ);
        report.put("detachedQuestions", detachedQ);
        report.put("movedFlashcards", movedF);
        report.put("detachedFlashcards", detachedF);
        report.put("movedExercises", movedE);
        report.put("detachedExercises", detachedE);
        report.put("auxiliarySummariesPreserved", auxiliarySummaries);
        return report;
    }

    private static boolean isMacroPlanted(String text, List<String> tags) {
        if (!MacroSeedSignatures.matchesText(text)) return false;
        if (ContentReadiness.hasGenericTag(tags)) return false;
        if (tags != null && tags.contains(ContentReadiness.TAG_NODE_PACK)) return false;
        return MacroSeedSignatures.macroSourceOf(text) != null;
    }

    private static int totalChanges(Map<String, Object> report) {
        int total = 0;
        for (String key : List.of("movedQuestions", "detachedQuestions", "movedFlashcards",
                "detachedFlashcards", "movedExercises", "detachedExercises")) {
            total += ((Number) report.getOrDefault(key, 0)).intValue();
        }
        return total;
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
