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
@Schema(description = "Standard paginated response wrapper")
@Data
@Builder
public class PageResponse<T> {

    public PageResponse() {
    }

    public PageResponse(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.last = last;
    }

    @ArraySchema(
            arraySchema = @Schema(description = "Items in the current page")
    )
    private List<T> content;
    @Schema(description = "Zero-based current page index", example = "0")
    private int page;
    @Schema(description = "Requested page size (max 100)", example = "20")
    private int size;
    @Schema(description = "Total number of matching items across all pages", example = "42")
    private long totalElements;
    @Schema(description = "Total number of pages available", example = "3")
    private int totalPages;
    @Schema(description = "True if this is the final page", example = "false")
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