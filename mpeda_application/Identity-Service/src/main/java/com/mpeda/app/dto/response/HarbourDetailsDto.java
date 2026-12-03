package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Fishing harbour master record details for user's home port")
public record HarbourDetailsDto(
        @Schema(description = "Unique identifier of the harbour", example = "4ba85f64-5717-4562-b3fc-2c963f66afa7")
        UUID id,

        @Schema(description = "Unique fishing harbour identification code", example = "HBR-COCHIN-01")
        String code,

        @Schema(description = "Official name of the fishing harbour", example = "Cochin Fisheries Harbour")
        String name,

        @Schema(description = "Coastal State or Union Territory", example = "Kerala")
        String state,

        @Schema(description = "Country of location", example = "INDIA")
        String country,

        @Schema(description = "Harbour GPS latitude coordinates", example = "9.931233")
        BigDecimal latitude,

        @Schema(description = "Harbour GPS longitude coordinates", example = "76.267304")
        BigDecimal longitude,

        @Schema(description = "Active operational status of the harbour", example = "true")
        Boolean active
) {
}
