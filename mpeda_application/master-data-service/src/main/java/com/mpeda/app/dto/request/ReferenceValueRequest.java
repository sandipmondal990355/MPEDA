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

    @Schema(description = "* [REQUIRED] Reference category lookup domain (e.g., PACKAGING_TYPE, PRESERVATION_METHOD, ICE_TYPE, GRADE; max 80 chars)", example = "PACKAGING_TYPE", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Reference type is required")
    @Size(max = 80, message = "Type must not exceed 80 characters")
    private String type;

    @Schema(description = "* [REQUIRED] System programmatic lookup code (unique within type; max 80 chars)", example = "BLOCK_FROZEN", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Reference code is required")
    @Size(max = 80, message = "Code must not exceed 80 characters")
    private String code;

    @Schema(description = "* [REQUIRED] User-facing descriptive display title (max 200 chars)", example = "Block Frozen Carton (2kg / 10kg)", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Display label is required")
    @Size(max = 200, message = "Label must not exceed 200 characters")
    private String label;

    @Schema(description = "* [REQUIRED] Ordering index for UI dropdowns (defaults to 0)", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Sort order is required")
    @Builder.Default
    private Integer sortOrder = 0;

    @Schema(description = "* [REQUIRED] Active lookup status flag (defaults to true)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
