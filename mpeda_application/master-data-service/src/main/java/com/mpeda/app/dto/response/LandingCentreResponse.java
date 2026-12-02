package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Fish landing centre master record response")
public class LandingCentreResponse {
    @Schema(description = "Unique identifier of the landing centre", example = "6fa85f64-5717-4562-b3fc-2c963f66afa9")
    private UUID id;

    @Schema(description = "UUID of parent fishing harbour", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
    private UUID harbourId;

    @Schema(description = "Name of parent fishing harbour", example = "Cochin Fisheries Harbour")
    private String harbourName;

    @Schema(description = "Landing centre unique code", example = "LC-MUNAMBAM-01")
    private String code;

    @Schema(description = "Official landing centre name", example = "Munambam Mini Landing Quay")
    private String name;

    @Schema(description = "GPS latitude coordinates", example = "10.183421")
    private BigDecimal latitude;

    @Schema(description = "GPS longitude coordinates", example = "76.174823")
    private BigDecimal longitude;

    @Schema(description = "Operational active status flag", example = "true")
    private Boolean active;
}
