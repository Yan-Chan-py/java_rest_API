package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record TeacherSummaryDto(Long id, String fullName, String email, String department) {}
