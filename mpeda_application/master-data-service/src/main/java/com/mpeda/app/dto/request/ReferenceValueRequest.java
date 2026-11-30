package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating reference lookup values")
public class ReferenceValueRequest {

    @Schema(description = "Reference category lookup domain (e.g. PACKAGING_TYPE, PRESERVATION_METHOD)", example = "PACKAGING_TYPE")
    @NotBlank(message = "Reference type is required")
    @Size(max = 80, message = "Type must not exceed 80 characters")
    private String type;

    @Schema(description = "System programmatic lookup code", example = "BLOCK_FROZEN")
    @NotBlank(message = "Reference code is required")
    @Size(max = 80, message = "Code must not exceed 80 characters")
    private String code;

    @Schema(description = "User-facing descriptive display title", example = "Block Frozen Carton (2kg / 10kg)")
    @NotBlank(message = "Display label is required")
    @Size(max = 200, message = "Label must not exceed 200 characters")
    private String label;

    @Schema(description = "Ordering index for UI dropdowns", example = "1")
    @NotNull(message = "Sort order is required")
    @Builder.Default
    private Integer sortOrder = 0;

    @Schema(description = "Active lookup status flag", example = "true")
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
