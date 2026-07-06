package ua.university.sms.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record EnrollmentCreateRequest(@NotNull Long studentId,
        @NotNull Long courseId,
        @NotNull Integer academicYear,
        @Min(1) @Max(2) @NotNull Integer semester) {}
