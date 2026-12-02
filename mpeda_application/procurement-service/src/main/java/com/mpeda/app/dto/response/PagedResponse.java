package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Paginated collection response")
public class PagedResponse<T> {

    @ArraySchema(
            arraySchema = @Schema(description = "List of items on the current page")
    )
    private List<T> content;

    @Schema(description = "Zero-based current page index", example = "0")
    private int pageNumber;

    @Schema(description = "Number of items requested per page", example = "20")
    private int pageSize;

    @Schema(description = "Total number of matching records across all pages", example = "42")
    private long totalElements;

    @Schema(description = "Total number of available pages", example = "3")
    private int totalPages;

    @Schema(description = "Whether this is the last page", example = "false")
    private boolean isLast;

    public static <T> PagedResponse<T> fromPage(Page<T> page) {
        return PagedResponse.<T>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }
}
