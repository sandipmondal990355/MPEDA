package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Generic page envelope; used for ShipmentPage and LogisticsEventPage. */
@Schema(description = "Paginated response envelope")
public record PageResponse<T>(
        @ArraySchema(
                arraySchema = @Schema(description = "List of records on the current page")
        )
        List<T> content,

        @Schema(description = "Zero-based page index", example = "0")
        int page,

        @Schema(description = "Requested page size", example = "20")
        int size,

        @Schema(description = "Total number of matching records across all pages", example = "42")
        long totalElements,

        @Schema(description = "Total number of available pages", example = "3")
        int totalPages) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
