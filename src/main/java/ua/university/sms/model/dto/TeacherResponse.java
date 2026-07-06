package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record TeacherResponse(Long id, String lastName, String firstName, String middleName,
        String email, String department) {}
