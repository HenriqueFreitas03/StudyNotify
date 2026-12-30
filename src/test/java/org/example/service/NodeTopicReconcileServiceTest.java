package org.example.service;

import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.example.repository.FlashcardRepository;
import org.example.repository.QuestionRepository;
import org.example.repository.SummaryRepository;
import org.example.repository.TopicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reconciliacao nao destrutiva M3: reaponta macro plantada, preserva dados e e idempotente. */
@ExtendWith(MockitoExtension.class)
class NodeTopicReconcileServiceTest {

    @Mock private TopicRepository topicRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private FlashcardRepository flashcardRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private SummaryRepository summaryRepository;

    private NodeTopicReconcileService service;

    @BeforeEach
    void setUp() {
        service = new NodeTopicReconcileService(topicRepository, questionRepository,
                flashcardRepository, exerciseRepository, summaryRepository);
    }

    private static Topic topic(long id, String name) {
        Topic t = new Topic();
        t.setId(id);
        t.setName(name);
        return t;
    }

    @Test
    void reconcile_repointsMacroItemsFromNodeTopicWithoutDeletingRows() {
        Topic node = topic(30L, "SQL e modelagem relacional");
        Topic macro = topic(7L, "Bancos de dados e armazenamento");
        Topic otherMacro = topic(10L, "Testes automatizados");
        Question sharedQuestion = new Question();
        sharedQuestion.setId(103L);
        sharedQuestion.setText("Pergunta macro no topico compartilhado");
        sharedQuestion.setTopic(otherMacro);

        String macroQuestion = "O que faz uma chave primária?";
        Question q = new Question();
        q.setId(100L);
        q.setText(macroQuestion);
        q.setTopic(node);
        q.setTags(List.of("seed", "curado"));
        Question nodeSpecific = new Question();
        nodeSpecific.setId(101L);
        nodeSpecific.setText("Qual indice composto atende filtro por cliente e status?");
        nodeSpecific.setTopic(node);

        Flashcard f = new Flashcard();
        f.setId(200L);
        f.setFront("Qual a diferença entre INNER JOIN e LEFT JOIN?");
        f.setBack("Conteudo preservado");
        f.setTopic(node);
        f.setTags(List.of("seed", "curado"));
        f.setLastReviewedAt(java.time.LocalDateTime.of(2026, 12, 20, 10, 30));
        f.setRepetitions(4);

        Exercise ex = new Exercise();
        ex.setId(300L);
        ex.setTitle("O que significa ACID?");
        ex.setTopic(node);
        ex.setTags(List.of("seed", "curado"));

        Question macroOwn = new Question();
        macroOwn.setId(102L);
        macroOwn.setText("Pergunta ja existente no topico macro");
        macroOwn.setTopic(otherMacro);

        when(topicRepository.findAll()).thenReturn(List.of(node, macro, otherMacro));
        when(questionRepository.findByTopicId(30L)).thenReturn(List.of(q, nodeSpecific));
        when(questionRepository.findByTopicId(7L)).thenReturn(List.of(macroOwn));
        when(questionRepository.findByTopicId(10L)).thenReturn(List.of(sharedQuestion));
        when(flashcardRepository.findByTopicId(30L)).thenReturn(List.of(f));
        when(flashcardRepository.findByTopicId(7L)).thenReturn(List.of());
        when(flashcardRepository.findByTopicId(10L)).thenReturn(List.of());
        when(exerciseRepository.findByTopicId(30L)).thenReturn(List.of(ex));
        when(summaryRepository.findByTopicId(30L)).thenReturn(List.of());

        Map<String, Object> report = service.reconcile();

        assertEquals(1, report.get("movedQuestions"));
        assertEquals(1, report.get("movedFlashcards"));
        assertEquals(1, report.get("movedExercises"));
        assertEquals(1, report.get("scannedTopics"));
        assertEquals(2, report.get("skippedMacroTopics"));
        assertSame(otherMacro, sharedQuestion.getTopic(), "Topico macro compartilhado nao e esvaziado");
        assertSame(macro, q.getTopic());
        assertSame(macro, f.getTopic());
        assertSame(macro, ex.getTopic());
        assertSame(node, nodeSpecific.getTopic());
        assertEquals(4, f.getRepetitions());
        assertEquals(java.time.LocalDateTime.of(2026, 12, 20, 10, 30), f.getLastReviewedAt());

        verify(questionRepository).save(q);
        verify(flashcardRepository).save(f);
        verify(exerciseRepository).save(ex);
        verify(questionRepository, never()).save(nodeSpecific);
        verify(questionRepository, never()).delete(any());
        verify(flashcardRepository, never()).delete(any());
        verify(exerciseRepository, never()).delete(any());
    }

    @Test
    void reconcile_detachesWhenTargetMacroAlreadyHasTheSameText() {
        Topic node = topic(31L, "Cache e NoSQL");
        Topic macro = topic(7L, "Bancos de dados e armazenamento");
        String text = "O que faz uma chave primária?";

        Question incoming = new Question();
        incoming.setId(400L);
        incoming.setText(text);
        incoming.setTopic(node);
        incoming.setTags(List.of("seed", "curado"));
        Question existing = new Question();
        existing.setId(401L);
        existing.setText(text);
        existing.setTopic(macro);

        when(topicRepository.findAll()).thenReturn(List.of(node, macro));
        when(questionRepository.findByTopicId(31L)).thenReturn(List.of(incoming));
        when(questionRepository.findByTopicId(7L)).thenReturn(List.of(existing));
        when(flashcardRepository.findByTopicId(31L)).thenReturn(List.of());
        when(flashcardRepository.findByTopicId(7L)).thenReturn(List.of());
        when(exerciseRepository.findByTopicId(31L)).thenReturn(List.of());
        when(summaryRepository.findByTopicId(31L)).thenReturn(List.of());

        Map<String, Object> report = service.reconcile();

        assertEquals(0, report.get("movedQuestions"));
        assertEquals(1, report.get("detachedQuestions"));
        assertNull(incoming.getTopic(), "Colisao unique: destacar sem apagar");
        assertSame(macro, existing.getTopic());
        verify(questionRepository).save(incoming);
        verify(questionRepository, never()).delete(any());
    }

    @Test
    void reconcile_isIdempotentAndNeverTouchesNodePackItemsOrMacroTopics() {
        Topic node = topic(32L, "REST, OpenAPI e validacao");
        String macroText = "O que é uma exceção checked?";
        Question nodePack = new Question();
        nodePack.setId(500L);
        nodePack.setText(macroText);
        nodePack.setTopic(node);
        nodePack.setTags(List.of(ContentReadiness.TAG_NODE_PACK));

        // Topico com nome macro e id different: continua protegido pelo nome canonico.
        Topic macroNamed = topic(9L, "Linguagem de programação e estrutura de código");
        Question macroQuestion = new Question();
        macroQuestion.setId(501L);
        macroQuestion.setText(macroText);
        macroQuestion.setTopic(macroNamed);
        macroQuestion.setTags(List.of("seed", "curado"));

        when(topicRepository.findAll()).thenReturn(List.of(node, macroNamed));
        when(questionRepository.findByTopicId(9L)).thenReturn(List.of(macroQuestion));
        when(flashcardRepository.findByTopicId(9L)).thenReturn(List.of());
        when(questionRepository.findByTopicId(32L)).thenReturn(List.of(nodePack));
        when(flashcardRepository.findByTopicId(32L)).thenReturn(List.of());
        when(exerciseRepository.findByTopicId(32L)).thenReturn(List.of());
        when(summaryRepository.findByTopicId(32L)).thenReturn(List.of());

        Map<String, Object> first = service.reconcile();
        for (String key : List.of("movedQuestions", "detachedQuestions", "movedFlashcards",
                "detachedFlashcards", "movedExercises", "detachedExercises")) {
            assertEquals(0, first.get(key), key);
        }
        assertSame(node, nodePack.getTopic());
        assertSame(macroNamed, macroQuestion.getTopic());
        verify(questionRepository, never()).save(any());
    }
}
