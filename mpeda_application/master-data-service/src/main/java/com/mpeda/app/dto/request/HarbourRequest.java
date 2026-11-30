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

    @Schema(description = "Unique fishing harbour identification code", example = "HBR-COCHIN-01")
    @NotBlank(message = "Harbour code is required")
    @Size(max = 40, message = "Harbour code must not exceed 40 characters")
    private String code;

    @Schema(description = "Official name of the fishing harbour", example = "Cochin Fisheries Harbour")
    @NotBlank(message = "Harbour name is required")
    @Size(max = 200, message = "Harbour name must not exceed 200 characters")
    private String name;

    @Schema(description = "Coastal State or Union Territory", example = "Kerala")
    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Schema(description = "Country of location", example = "INDIA")
    @NotBlank(message = "Country is required")
    @Size(max = 100, message = "Country must not exceed 100 characters")
    @Builder.Default
    private String country = "INDIA";

    @Schema(description = "Harbour GPS latitude coordinates", example = "9.931233")
    private BigDecimal latitude;

    @Schema(description = "Harbour GPS longitude coordinates", example = "76.267304")
    private BigDecimal longitude;

    @Schema(description = "Active operational status of the harbour", example = "true")
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
