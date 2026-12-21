package org.example.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.entity.Exercise;
import org.example.entity.Flashcard;
import org.example.entity.Question;
import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.ExerciseRepository;
import org.example.repository.FlashcardRepository;
import org.example.repository.QuestionRepository;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.example.repository.TopicRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TopicRepository topicRepository;
    @MockBean
    private SummaryRepository summaryRepository;
    @MockBean
    private RoadmapNodeRepository nodeRepository;
    @MockBean
    private RoadmapRepository roadmapRepository;
    @MockBean
    private QuestionRepository questionRepository;
    @MockBean
    private FlashcardRepository flashcardRepository;
    @MockBean
    private ExerciseRepository exerciseRepository;

    @Test
    void shortQuery_returnsEmptyWithoutTouchingRepositories() throws Exception {
        mockMvc.perform(get("/api/search").param("q", "a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics.length()").value(0))
                .andExpect(jsonPath("$.hasMore").value(false));
        verifyNoInteractions(topicRepository, summaryRepository, nodeRepository,
                roadmapRepository, questionRepository, flashcardRepository, exerciseRepository);
    }

    @Test
    void search_ignoresAccents() throws Exception {
        Topic topic = topic(1L, "Questões de redes");
        when(topicRepository.findAll()).thenReturn(List.of(topic));

        mockMvc.perform(get("/api/search").param("q", "questoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics.length()").value(1))
                .andExpect(jsonPath("$.topics[0].name").value("Questões de redes"));
    }

    @Test
    void typeQuestion_returnsOnlyQuestionsAndSkipsOtherRepositories() throws Exception {
        Topic topic = topic(1L, "Java");
        Question question = new Question();
        question.setId(1L);
        question.setText("O que é encapsulamento?");
        question.setExplanation("Ocultar detalhes internos.");
        question.setTopic(topic);
        question.setDifficulty("MEDIUM");
        when(questionRepository.findAll()).thenReturn(List.of(question));

        mockMvc.perform(get("/api/search").param("q", "encapsulamento").param("type", "question"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(1))
                .andExpect(jsonPath("$.topics.length()").value(0))
                .andExpect(jsonPath("$.type").value("question"));
        verifyNoInteractions(topicRepository, summaryRepository, nodeRepository,
                roadmapRepository, flashcardRepository, exerciseRepository);
    }

    @Test
    void roadmapSlugFilter_isExact() throws Exception {
        Roadmap backend = roadmap(1L, "backend");
        Roadmap advanced = roadmap(2L, "backend-avancado");
        RoadmapNode node = node(1L, backend, "HTTP");
        RoadmapNode other = node(2L, advanced, "HTTP avançado");
        when(roadmapRepository.findAll()).thenReturn(List.of(backend, advanced));
        when(nodeRepository.findAll()).thenReturn(List.of(node, other));

        mockMvc.perform(get("/api/search").param("q", "http").param("type", "node")
                        .param("roadmapSlug", "backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodes.length()").value(1))
                .andExpect(jsonPath("$.nodes[0].roadmapSlug").value("backend"));
    }

    @Test
    void difficultyFilter_isCaseInsensitive() throws Exception {
        Topic topic = topic(1L, "Java");
        Question easy = question(1L, "Conceito fácil", topic, "EASY");
        Question hard = question(2L, "Conceito difícil", topic, "HARD");
        when(questionRepository.findAll()).thenReturn(List.of(easy, hard));

        mockMvc.perform(get("/api/search").param("q", "conceito").param("type", "question")
                        .param("difficulty", "medium"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.questions.length()").value(0));
    }

    @Test
    void limit_isAppliedPerGroupAndHasMoreSignalsTruncation() throws Exception {
        List<Topic> topics = IntStream.range(1, 5)
                .mapToObj(i -> topic((long) i, "Redes " + i))
                .toList();
        when(topicRepository.findAll()).thenReturn(topics);

        String json = mockMvc.perform(get("/api/search").param("q", "redes")
                        .param("type", "topic").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topics.length()").value(2))
                .andExpect(jsonPath("$.limit").value(2))
                .andExpect(jsonPath("$.hasMore").value(true))
                .andReturn().getResponse().getContentAsString();

        JsonNode body = objectMapper.readTree(json);
        assertThat(body.path("topics")).hasSize(2);
    }

    @Test
    void summaryResult_exposesSourceUrl() throws Exception {
        Topic topic = topic(1L, "Java");
        Summary summary = new Summary();
        summary.setId(1L);
        summary.setTitle("Resumo de Java");
        summary.setContent("Conteúdo sobre Java");
        summary.setTopic(topic);
        summary.setSourceUrl("https://dev.java/");
        when(summaryRepository.findAll()).thenReturn(List.of(summary));

        mockMvc.perform(get("/api/search").param("q", "java").param("type", "summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summaries[0].sourceUrl").value("https://dev.java/"));
    }

    private static Topic topic(Long id, String name) {
        Topic t = new Topic();
        t.setId(id);
        t.setName(name);
        return t;
    }

    private static Question question(Long id, String text, Topic topic, String difficulty) {
        Question q = new Question();
        q.setId(id);
        q.setText(text);
        q.setTopic(topic);
        q.setDifficulty(difficulty);
        return q;
    }

    private static Roadmap roadmap(Long id, String slug) {
        Roadmap r = new Roadmap();
        r.setId(id);
        r.setSlug(slug);
        return r;
    }

    private static RoadmapNode node(Long id, Roadmap roadmap, String title) {
        RoadmapNode n = new RoadmapNode();
        n.setId(id);
        n.setRoadmap(roadmap);
        n.setTitle(title);
        return n;
    }
}
