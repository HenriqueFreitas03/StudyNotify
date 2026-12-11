package org.example.controller;

import org.example.entity.StudyGoal;
import org.example.service.StudyGoalService;
import org.example.service.StudyPlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudyPlanController.class)
class StudyPlanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudyPlanService planService;

    @MockBean
    private StudyGoalService goalService;

    @Test
    void today_shouldReturnPayload() throws Exception {
        when(planService.today(anyString())).thenReturn(Map.of("roadmapSlug", "backend"));
        mockMvc.perform(get("/api/study-plan/today").param("slug", "backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roadmapSlug").value("backend"));
    }

    @Test
    void refresh_shouldReturnPayload() throws Exception {
        when(planService.today(any())).thenReturn(Map.of("roadmapSlug", "backend"));
        when(planService.refreshToday()).thenReturn(1);
        mockMvc.perform(post("/api/study-plan/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void taskProgress_shouldReturnTask() throws Exception {
        when(planService.adjustTaskProgress(anyLong(), anyInt())).thenReturn(Map.of("id", 1, "progressCount", 2));
        mockMvc.perform(post("/api/study-plan/tasks/1/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressCount").value(2));
    }

    @Test
    void goal_shouldReturnGoal() throws Exception {
        StudyGoal goal = new StudyGoal();
        goal.setRoadmapSlug("backend");
        when(goalService.get()).thenReturn(goal);
        mockMvc.perform(get("/api/study-plan/goal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roadmapSlug").value("backend"));
    }

    @Test
    void updateGoal_shouldReturnGoal() throws Exception {
        StudyGoal goal = new StudyGoal();
        goal.setDailyPages(6);
        when(goalService.update(any(), any(), any(), any(), any(), any(), any())).thenReturn(goal);
        mockMvc.perform(put("/api/study-plan/goal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dailyPages\":6}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyPages").value(6));
    }
}
