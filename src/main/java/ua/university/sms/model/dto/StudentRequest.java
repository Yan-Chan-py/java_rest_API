package ua.university.sms.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import ua.university.sms.model.entity.StudentStatus;

@Builder
public record StudentRequest(
        @NotBlank String lastName,
        @NotBlank String firstName,
        String middleName,
        @NotBlank @Email String email,
        @NotNull StudentStatus status,
        @NotNull Integer academicYearStart) {}
