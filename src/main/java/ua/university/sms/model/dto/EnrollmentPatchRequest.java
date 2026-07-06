package ua.university.sms.model.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Builder;

/** Partial update — null means leave unchanged */
@Builder
public record EnrollmentPatchRequest(
        @DecimalMin("0.0") @DecimalMax("100.0") Double grade,
        Boolean paid) {}
