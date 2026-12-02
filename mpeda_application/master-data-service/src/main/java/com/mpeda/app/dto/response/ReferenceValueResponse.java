package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Reference lookup key-value pair response")
public class ReferenceValueResponse {
    @Schema(description = "Unique identifier of the reference value", example = "2da85f64-5717-4562-b3fc-2c963f66afa3")
    private UUID id;

    @Schema(description = "Reference category lookup domain", example = "PACKAGING_TYPE")
    private String type;

    @Schema(description = "System programmatic lookup code", example = "BLOCK_FROZEN")
    private String code;

    @Schema(description = "User-facing descriptive display title", example = "Block Frozen Carton (2kg / 10kg)")
    private String label;

    @Schema(description = "Ordering index for UI dropdowns", example = "1")
    private Integer sortOrder;

    @Schema(description = "Active lookup status flag", example = "true")
    private Boolean active;
}
