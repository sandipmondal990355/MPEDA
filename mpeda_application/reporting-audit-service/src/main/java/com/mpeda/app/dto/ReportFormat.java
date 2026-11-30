package com.mpeda.app.dto;

import com.mpeda.app.exception.BadRequestException;

import java.util.Locale;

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
