package com.mpeda.app.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standardized API response envelope wrapping operation status, message, payload data, and timestamp")
public record ApiResponse<T>(
    @Schema(description = "Indicates whether the API request succeeded", example = "true")
    boolean success,
    @Schema(description = "Human-readable status or outcome message", example = "Document fetched successfully")
    String message,
    @Schema(description = "Response payload data (omitted when null)")
    T data,
    @Schema(description = "Server timestamp when the response was generated", example = "2026-04-10T10:15:30")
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
