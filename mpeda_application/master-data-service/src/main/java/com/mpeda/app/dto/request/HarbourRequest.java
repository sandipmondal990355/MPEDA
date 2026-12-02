package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating fishing harbour master records")
public class HarbourRequest {

    @Schema(description = "* [REQUIRED] Unique fishing harbour identification code (max 40 chars)", example = "HBR-COCHIN-01", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Harbour code is required")
    @Size(max = 40, message = "Harbour code must not exceed 40 characters")
    private String code;

    @Schema(description = "* [REQUIRED] Official name of the fishing harbour (max 200 chars)", example = "Cochin Fisheries Harbour", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Harbour name is required")
    @Size(max = 200, message = "Harbour name must not exceed 200 characters")
    private String name;

    @Schema(description = "[OPTIONAL] Coastal State or Union Territory (max 100 chars)", example = "Kerala", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Schema(description = "* [REQUIRED] Country of location (max 100 chars; defaults to INDIA)", example = "INDIA", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Country is required")
    @Size(max = 100, message = "Country must not exceed 100 characters")
    @Builder.Default
    private String country = "INDIA";

    @Schema(description = "[OPTIONAL] Harbour GPS latitude coordinates", example = "9.931233", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private BigDecimal latitude;

    @Schema(description = "[OPTIONAL] Harbour GPS longitude coordinates", example = "76.267304", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private BigDecimal longitude;

    @Schema(description = "* [REQUIRED] Active operational status of the harbour (defaults to true)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
