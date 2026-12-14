package org.example.service;

import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.entity.Topic;
import org.example.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TopicServiceTest {

    @Mock private TopicRepository repository;
    @Mock private SummaryRepository summaryRepository;
    @Mock private RoadmapNodeRepository roadmapNodeRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private FlashcardRepository flashcardRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private StudyNoteRepository studyNoteRepository;
    @Mock private StudySessionRepository studySessionRepository;
    @Mock private FeedSourceRepository feedSourceRepository;
    @Mock private FeedItemRepository feedItemRepository;
    @Mock private RoadmapItemRepository roadmapItemRepository;
    @Mock private QuestionDraftRepository questionDraftRepository;
    @Mock private StudyPlanTaskRepository studyPlanTaskRepository;
    @Mock private StudyRunRepository studyRunRepository;

    @InjectMocks
    private TopicService service;

    @Test
    void findAll_delegatesToRepository() {
        when(repository.findAll()).thenReturn(List.of());
        assertEquals(0, service.findAll().size());
    }

    @Test
    void create_savesTopic() {
        Topic saved = new Topic();
        saved.setName("Java");
        when(repository.save(any(Topic.class))).thenReturn(saved);

        Topic result = service.create("Java", "desc", "#fff");
        assertEquals("Java", result.getName());
        verify(repository).save(any(Topic.class));
    }

    @Test
    void findById_missing_throws() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.findById(99L));
    }

    @Test
    void delete_detachesReferencesAndDeletes() {
        Topic topic = new Topic();
        topic.setId(1L);
        topic.setName("Java");
        Summary summary = new Summary();
        summary.setTopic(topic);
        RoadmapNode node = new RoadmapNode();
        node.setTopic(topic);

        when(repository.findById(1L)).thenReturn(Optional.of(topic));
        when(summaryRepository.findByTopicId(1L)).thenReturn(List.of(summary));
        when(roadmapNodeRepository.findAll()).thenReturn(List.of(node));
        when(questionRepository.findByTopicId(1L)).thenReturn(List.of());
        when(flashcardRepository.findAll()).thenReturn(List.of());
        when(exerciseRepository.findByTopicId(1L)).thenReturn(List.of());
        when(documentRepository.findByTopicId(1L)).thenReturn(List.of());
        when(studyNoteRepository.findAll()).thenReturn(List.of());
        when(studySessionRepository.findAll()).thenReturn(List.of());
        when(feedSourceRepository.findAll()).thenReturn(List.of());
        when(feedItemRepository.findByTopicId(1L)).thenReturn(List.of());
        when(roadmapItemRepository.findAll()).thenReturn(List.of());
        when(questionDraftRepository.findByTopicId(1L)).thenReturn(List.of());
        when(studyPlanTaskRepository.findAll()).thenReturn(List.of());
        when(studyRunRepository.findAll()).thenReturn(List.of());

        service.delete(1L);

        assertEquals(null, summary.getTopic());
        assertEquals(null, node.getTopic());
        verify(summaryRepository).saveAll(anyList());
        verify(roadmapNodeRepository).saveAll(anyList());
        verify(repository).delete(topic);
    }

    @Test
    void delete_missing_isNoop() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        service.delete(99L);
        verify(repository, never()).delete(any());
    }

    @Test
    void count_delegates() {
        when(repository.count()).thenReturn(4L);
        assertEquals(4L, service.count());
    }
}
