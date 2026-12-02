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

    @Schema(description = "* [REQUIRED] UUID of parent fishing harbour (fetch valid IDs from GET /api/v1/harbours)", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Harbour ID is required")
    private UUID harbourId;

    @Schema(description = "* [REQUIRED] Landing centre unique code (max 40 chars)", example = "LC-MUNAMBAM-01", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Landing centre code is required")
    @Size(max = 40, message = "Code must not exceed 40 characters")
    private String code;

    @Schema(description = "* [REQUIRED] Official landing centre name (max 200 chars)", example = "Munambam Mini Landing Quay", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Landing centre name is required")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    private String name;

    @Schema(description = "[OPTIONAL] GPS latitude coordinates", example = "10.183421", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private BigDecimal latitude;

    @Schema(description = "[OPTIONAL] GPS longitude coordinates", example = "76.174823", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private BigDecimal longitude;

    @Schema(description = "* [REQUIRED] Operational active status flag (defaults to true)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
