package org.example.service;

import org.example.dto.DashboardSummary;
import org.example.entity.ChecklistItem;
import org.example.entity.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final ChecklistService checklistService;
    private final ProfileService profileService;
    private final TopicService topicService;
    private final QuestionService questionService;
    private final StudySessionService studySessionService;

    public DashboardService(ChecklistService checklistService, ProfileService profileService, TopicService topicService, QuestionService questionService, StudySessionService studySessionService) {
        this.checklistService = checklistService;
        this.profileService = profileService;
        this.topicService = topicService;
        this.questionService = questionService;
        this.studySessionService = studySessionService;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        List<ChecklistItem> items = checklistService.findAll();
        long total = items.size();
        long completed = items.stream().filter(ChecklistItem::isCompleted).count();
        Profile profile = profileService.get();
        return new DashboardSummary(
                profile != null ? profile.getName() : "Henrique",
                topicService.count(),
                total,
                completed,
                questionService.countAnsweredQuestions(),
                questionService.countCorrectAnswers(),
                questionService.accuracyPercent(),
                studySessionService.totalFocusMinutes()
        );
    }
}
