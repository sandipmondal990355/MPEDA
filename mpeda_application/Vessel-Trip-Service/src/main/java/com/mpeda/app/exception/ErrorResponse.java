package com.mpeda.app.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Standard error response returned by Vessel-Trip-Service")
public record ErrorResponse(
        @Schema(description = "UTC timestamp when the error occurred", example = "2026-10-15T08:12:30.123Z")
        Instant timestamp,
        @Schema(description = "HTTP status code", example = "400")
        int status,
        @Schema(description = "HTTP status reason phrase", example = "Bad Request")
        String error,
        @Schema(description = "Human-readable error description", example = "Validation failed")
        String message,
        @Schema(description = "Request URI path that triggered the error", example = "/api/v1/trips/start")
        String path,
        @Schema(description = "Field-level validation errors, if applicable")
        List<FieldViolation> violations) {

    @Schema(description = "Individual bean-validation field failure")
    public record FieldViolation(
            @Schema(description = "Name of the invalid request field or parameter", example = "latitude")
            String field,
            @Schema(description = "Validation failure reason", example = "must be less than or equal to 90")
            String message) {}
}