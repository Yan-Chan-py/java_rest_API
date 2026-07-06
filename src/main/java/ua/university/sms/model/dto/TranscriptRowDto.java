package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record TranscriptRowDto(
        String courseCode,
        String courseTitle,
        Integer credits,
        Integer academicYear,
        Integer semester,
        Double grade,
        Boolean paid) {}
