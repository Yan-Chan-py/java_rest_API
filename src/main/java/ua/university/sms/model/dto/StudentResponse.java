package ua.university.sms.model.dto;

import lombok.Builder;
import ua.university.sms.model.entity.StudentStatus;

@Builder
public record StudentResponse(
        Long id,
        String lastName,
        String firstName,
        String middleName,
        String email,
        StudentStatus status,
        Integer academicYearStart,
        Double weightedGradeAverage) {}
