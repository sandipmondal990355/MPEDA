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
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating fish landing centre master data")
public class LandingCentreRequest {

    @Schema(description = "UUID of parent fishing harbour", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
    @NotNull(message = "Harbour ID is required")
    private UUID harbourId;

    @Schema(description = "Landing centre unique code", example = "LC-MUNAMBAM-01")
    @NotBlank(message = "Landing centre code is required")
    @Size(max = 40, message = "Code must not exceed 40 characters")
    private String code;

    @Schema(description = "Landing centre name", example = "Munambam Mini Landing Quay")
    @NotBlank(message = "Landing centre name is required")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    private String name;

    @Schema(description = "GPS latitude coordinates", example = "10.183421")
    private BigDecimal latitude;

    @Schema(description = "GPS longitude coordinates", example = "76.174823")
    private BigDecimal longitude;

    @Schema(description = "Operational active status", example = "true")
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
