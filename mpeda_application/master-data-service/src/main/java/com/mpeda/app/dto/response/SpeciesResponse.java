package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "FAO fish species master record response")
public class SpeciesResponse {
    @Schema(description = "Unique identifier of the species", example = "5ea85f64-5717-4562-b3fc-2c963f66afa4")
    private UUID id;

    @Schema(description = "FAO 3-alpha species identification code", example = "YFT")
    private String faocode;

    @Schema(description = "Standard international common commercial name", example = "Yellowfin Tuna")
    private String commonName;

    @Schema(description = "Full binomial taxonomic scientific name", example = "Thunnus albacares")
    private String scientificName;

    @Schema(description = "Flag indicating whether species is active in trade operations", example = "true")
    private Boolean active;

    @Schema(description = "Record creation timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime createdAt;

    @Schema(description = "Record last update timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime updatedAt;
}
