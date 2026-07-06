package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record GpaStatisticDto(Double averageNumericalGrade, Long gradedEnrollmentCount,
        String description) {}
