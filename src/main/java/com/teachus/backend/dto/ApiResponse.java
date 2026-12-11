package com.teachus.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standardized API success wrapper")
public record ApiResponse<T>(
    @Schema(example = "true") boolean success,
    @Schema(example = "Operation successful") String message,
    T data
) {
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }

    public static ApiResponse<Void> ok(String message) {
        return new ApiResponse<>(true, message, null);
    }
}