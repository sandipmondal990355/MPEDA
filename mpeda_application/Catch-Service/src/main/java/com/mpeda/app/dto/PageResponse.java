package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Generic page wrapper: serves as TripPage, HaulPage and TripEventPage. */
@Schema(description = "Generic paginated response wrapper containing page items and pagination metadata.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    @ArraySchema(
            arraySchema = @Schema(description = "List of items in the current page")
    )
    private List<T> content;

    @Schema(description = "Zero-based current page index", example = "0")
    private int page;

    @Schema(description = "Maximum number of items per page", example = "20")
    private int size;

    @Schema(description = "Total number of matching elements across all pages", example = "42")
    private long totalElements;

    @Schema(description = "Total number of available pages", example = "3")
    private int totalPages;

    @Schema(description = "Indicates whether this is the final page", example = "false")
    private boolean last;

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return PageResponse.<T>builder()
                .content(page.getContent().stream().map(mapper).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }
}
