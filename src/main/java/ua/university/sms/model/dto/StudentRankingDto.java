package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record StudentRankingDto(Long studentId, String studentFullName, Double weightedGradeAverage,
        Integer rank) {}
