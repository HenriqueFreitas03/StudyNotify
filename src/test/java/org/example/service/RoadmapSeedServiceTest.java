package org.example.service;

import org.example.entity.Roadmap;
import org.example.entity.RoadmapNode;
import org.example.entity.Summary;
import org.example.repository.RoadmapItemRepository;
import org.example.repository.RoadmapNodeRepository;
import org.example.repository.RoadmapRepository;
import org.example.repository.SummaryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoadmapSeedServiceTest {

    @Mock
    private RoadmapRepository roadmapRepository;

    @Mock
    private RoadmapNodeRepository nodeRepository;

    @Mock
    private SummaryRepository summaryRepository;

    @Mock
    private RoadmapItemRepository roadmapItemRepository;

    @Mock
    private TopicService topicService;

    @InjectMocks
    private RoadmapSeedService service;

    @Test
    void seedAll_createsFiveRoadmapsAndTheirNodes() {
        when(roadmapItemRepository.findAll()).thenReturn(java.util.List.of());
        when(roadmapRepository.findBySlugIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(roadmapRepository.save(any(Roadmap.class))).thenAnswer(i -> i.getArgument(0));
        when(nodeRepository.findByRoadmap_IdAndTitleIgnoreCase(any(), anyString())).thenReturn(Optional.empty());
        when(nodeRepository.save(any(RoadmapNode.class))).thenAnswer(i -> i.getArgument(0));
        Summary existing = new Summary();
        existing.setTitle("existente");
        when(summaryRepository.findFirstByTitleIgnoreCase(anyString())).thenReturn(Optional.of(existing));

        service.seedAll();

        verify(roadmapRepository, times(5)).save(any(Roadmap.class));
        verify(nodeRepository, atLeast(50)).save(any(RoadmapNode.class));
        verify(summaryRepository, never()).save(any(Summary.class));
    }

    @Test
    void seedAll_createsMissingSummaries() {
        when(roadmapItemRepository.findAll()).thenReturn(java.util.List.of());
        when(roadmapRepository.findBySlugIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(roadmapRepository.save(any(Roadmap.class))).thenAnswer(i -> i.getArgument(0));
        when(nodeRepository.findByRoadmap_IdAndTitleIgnoreCase(any(), anyString())).thenReturn(Optional.empty());
        when(nodeRepository.save(any(RoadmapNode.class))).thenAnswer(i -> i.getArgument(0));
        when(summaryRepository.findFirstByTitleIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(summaryRepository.save(any(Summary.class))).thenAnswer(i -> i.getArgument(0));

        service.seedAll();

        verify(summaryRepository, atLeast(40)).save(any(Summary.class));
    }
}
