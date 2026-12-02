package com.mpeda.app.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Standard error payload returned when an API request fails")
public class ErrorDetails {
    @Schema(description = "Timestamp when the error occurred", example = "2026-12-02T10:15:30+05:30")
    private OffsetDateTime timestamp;

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "HTTP error reason phrase", example = "Bad Request")
    private String error;

    @Schema(description = "Detailed error message", example = "Invalid request payload parameters.")
    private String message;

    @Schema(description = "Request URI path where the error occurred", example = "/api/v1/vessels")
    private String path;

    @Schema(description = "Field-level validation error messages (present on 400 Validation Failed responses)")
    private Map<String, String> validationErrors;
}
