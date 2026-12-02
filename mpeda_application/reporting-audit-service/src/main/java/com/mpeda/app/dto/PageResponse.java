package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** Page envelope; used as AuditEventPage. */
@Schema(description = "Paginated response envelope.")
public record PageResponse<T>(
        @ArraySchema(
                arraySchema = @Schema(description = "List of records for the current page.")
        )
        List<T> content,
        @Schema(description = "Zero-based current page index.", example = "0")
        int page,
        @Schema(description = "Requested page size.", example = "20")
        int size,
        @Schema(description = "Total number of matching elements across all pages.", example = "142")
        long totalElements,
        @Schema(description = "Total number of pages available.", example = "8")
        int totalPages) {

    public static <T> PageResponse<T> of(List<T> content, int page, int size, long total) {
        int pages = size == 0 ? 0 : (int) ((total + size - 1) / size);
        return new PageResponse<>(content, page, size, total, pages);
    }
}
