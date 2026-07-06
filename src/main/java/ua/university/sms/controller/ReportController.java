package ua.university.sms.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.university.sms.model.dto.GpaStatisticDto;
import ua.university.sms.model.dto.StudentRankingDto;
import ua.university.sms.service.ReportService;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Validated
@Tag(name = "Reports (GPA & rankings)")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/courses/{courseId}/average-grade")
    @Operation(summary = "Arithmetic mean grade for graded enrollments on a course")
    public GpaStatisticDto averageGradeForCourse(@PathVariable Long courseId) {
        return reportService.meanGradeForCourse(courseId);
    }

    @GetMapping("/terms/weighted-average-grade")
    @Operation(
            summary = "Credit-weighted mean grade pooled over all graded enrollments for a term "
                    + "(academicYear + semester)")
    public GpaStatisticDto pooledTermWeighted(
            @RequestParam Integer academicYear, @RequestParam @Min(1) @Max(2) Integer semester) {
        return reportService.pooledGpaForTerm(academicYear, semester);
    }

    @GetMapping("/students/top-by-gpa")
    @Operation(summary = "Top N students by personal credit-weighted mean grade across all graded courses")
    public List<StudentRankingDto> top(
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return reportService.topStudentsByWeightedGpa(limit);
    }
}
