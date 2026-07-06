package ua.university.sms.exception;

import java.time.Instant;
import java.util.Map;
import lombok.Builder;

@Builder
public record ApiError(int status, String error, String message, Instant timestamp, Map<String, String> fieldErrors) {}
