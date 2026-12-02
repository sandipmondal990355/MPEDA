package com.mpeda.app.dto;

import com.mpeda.app.exception.BadRequestException;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Locale;

@Schema(
        description = "Output format for generated regulatory reports. Blank or omitted defaults to JSON. Allowed values: JSON, CSV.",
        example = "JSON"
)
public enum ReportFormat {
    JSON, CSV;

    /** Blank/null means JSON. */
    public static ReportFormat parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return JSON;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unsupported format '" + raw + "'. Supported: JSON, CSV");
        }
    }
}
