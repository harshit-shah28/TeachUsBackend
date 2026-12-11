package com.teachus.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standardized API error response")
public record ApiErrorResponse(
    @Schema(example = "false") boolean success,
    @Schema(example = "Invalid college credentials.") String message,
    @Schema(example = "INVALID_CREDENTIALS") String errorCode,
    @Schema(example = "2026-12-10T06:30:00Z") Instant timestamp,
    Map<String, String> fieldErrors
) {
    public static ApiErrorResponse of(String message, String errorCode) {
        return new ApiErrorResponse(false, message, errorCode, Instant.now(), null);
    }

    public static ApiErrorResponse validation(String message, Map<String, String> fieldErrors) {
        return new ApiErrorResponse(false, message, "VALIDATION_ERROR", Instant.now(), fieldErrors);
    }
}