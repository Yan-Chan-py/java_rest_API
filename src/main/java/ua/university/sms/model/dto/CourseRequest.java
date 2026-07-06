package ua.university.sms.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

@Builder
public record CourseRequest(
        @NotBlank String code,
        @NotBlank String title,
        @Positive @NotNull Integer credits,
        @NotNull Long teacherId) {}
