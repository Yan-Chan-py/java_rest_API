package ua.university.sms.model.dto;

import lombok.Builder;

@Builder
public record CourseResponse(Long id, String code, String title, Integer credits, TeacherSummaryDto teacher) {}
