package ua.university.sms.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ua.university.sms.model.dto.GpaStatisticDto;
import ua.university.sms.model.dto.StudentRankingDto;
import ua.university.sms.service.ReportService;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void averageGradeForCourse_returnsStatistic() throws Exception {
        GpaStatisticDto stats = GpaStatisticDto.builder()
                .gradedEnrollmentCount(5L)
                .averageNumericalGrade(82.4)
                .description("Arithmetic mean grade on course id=3")
                .build();
        when(reportService.meanGradeForCourse(3L)).thenReturn(stats);

        mockMvc.perform(get("/api/reports/courses/3/average-grade"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradedEnrollmentCount").value(5L))
                .andExpect(jsonPath("$.averageNumericalGrade").value(82.4))
                .andExpect(jsonPath("$.description").value("Arithmetic mean grade on course id=3"));
    }

    @Test
    void pooledTermWeighted_withValidParams_returnsStatistic() throws Exception {
        GpaStatisticDto stats = GpaStatisticDto.builder()
                .gradedEnrollmentCount(12L)
                .averageNumericalGrade(87.5)
                .description("Credit-weighted mean grade for all graded enrollments in academic year 2023, semester 1")
                .build();
        when(reportService.pooledGpaForTerm(2023, 1)).thenReturn(stats);

        mockMvc.perform(get("/api/reports/terms/weighted-average-grade")
                        .param("academicYear", "2023")
                        .param("semester", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradedEnrollmentCount").value(12L))
                .andExpect(jsonPath("$.averageNumericalGrade").value(87.5));
    }

    @Test
    void pooledTermWeighted_withInvalidSemester_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/reports/terms/weighted-average-grade")
                        .param("academicYear", "2023")
                        .param("semester", "3")) // Max is 2
                .andExpect(status().isBadRequest());
    }

    @Test
    void top_returnsRankingsList() throws Exception {
        StudentRankingDto r1 = StudentRankingDto.builder()
                .rank(1)
                .studentId(10L)
                .studentFullName("Alice Smith")
                .weightedGradeAverage(94.5)
                .build();
        when(reportService.topStudentsByWeightedGpa(10)).thenReturn(List.of(r1));

        mockMvc.perform(get("/api/reports/students/top-by-gpa")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].studentId").value(10L))
                .andExpect(jsonPath("$[0].studentFullName").value("Alice Smith"))
                .andExpect(jsonPath("$[0].weightedGradeAverage").value(94.5));
    }

    @Test
    void top_withInvalidLimit_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/reports/students/top-by-gpa")
                        .param("limit", "0")) // Min is 1
                .andExpect(status().isBadRequest());
    }
}
