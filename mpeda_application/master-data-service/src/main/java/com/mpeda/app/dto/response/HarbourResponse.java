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
@Schema(description = "Fishing harbour master record response")
public class HarbourResponse {
    @Schema(description = "Unique identifier of the harbour", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
    private UUID id;

    @Schema(description = "Unique fishing harbour identification code", example = "HBR-COCHIN-01")
    private String code;

    @Schema(description = "Official name of the fishing harbour", example = "Cochin Fisheries Harbour")
    private String name;

    @Schema(description = "Coastal State or Union Territory", example = "Kerala")
    private String state;

    @Schema(description = "Country of location", example = "INDIA")
    private String country;

    @Schema(description = "Harbour GPS latitude coordinates", example = "9.931233")
    private BigDecimal latitude;

    @Schema(description = "Harbour GPS longitude coordinates", example = "76.267304")
    private BigDecimal longitude;

    @Schema(description = "Active operational status of the harbour", example = "true")
    private Boolean active;
}
