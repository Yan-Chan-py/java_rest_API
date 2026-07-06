package ua.university.sms.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record TeacherRequest(
        @NotBlank String lastName,
        @NotBlank String firstName,
        String middleName,
        @NotBlank @Email String email,
        @NotBlank String department) {}
