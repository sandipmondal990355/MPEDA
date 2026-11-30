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
@Schema(description = "Request payload for creating or updating fish species master data")
public class SpeciesRequest {

    @Schema(description = "FAO 3-alpha species identification code (e.g. YFT, SKJ, BET)", example = "YFT")
    @NotBlank(message = "FAO Code is required")
    @Size(max = 20, message = "FAO Code must not exceed 20 characters")
    private String faocode;

    @Schema(description = "Standard international common commercial name", example = "Yellowfin Tuna")
    @NotBlank(message = "Common name is required")
    @Size(max = 200, message = "Common name must not exceed 200 characters")
    private String commonName;

    @Schema(description = "Full binomial taxonomic scientific name", example = "Thunnus albacares")
    @NotBlank(message = "Scientific name is required")
    @Size(max = 250, message = "Scientific name must not exceed 250 characters")
    private String scientificName;

    @Schema(description = "Flag indicating whether species is active in trade operations", example = "true")
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
