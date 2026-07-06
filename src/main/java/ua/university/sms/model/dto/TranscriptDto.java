package ua.university.sms.model.dto;

import java.util.List;
import lombok.Builder;

@Builder
public record TranscriptDto(Long studentId, String studentFullName, Double weightedGradeAverage,
        List<TranscriptRowDto> rows) {}
