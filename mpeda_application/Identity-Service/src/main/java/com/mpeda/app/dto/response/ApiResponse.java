package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard API response envelope wrapping operation status, message, payload, and timestamp")
public record ApiResponse<T>(
    @Schema(description = "Indicates whether the API operation succeeded", example = "true")
    boolean success,

    @Schema(description = "Human-readable status message", example = "Operation completed successfully")
    String message,

    @Schema(description = "Response payload data")
    T data,

    @Schema(description = "Response generation timestamp", example = "2026-12-02T10:15:30")
    LocalDateTime timestamp
) {

    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(true, message, null, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null, LocalDateTime.now());
    }
}
