package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record EnrollmentResponse(
        Long id,
        Long studentId,
        Long courseId,
        String courseCode,
        String courseTitle,
        Integer academicYear,
        Integer semester,
        Double grade,
        Boolean paid) {}
