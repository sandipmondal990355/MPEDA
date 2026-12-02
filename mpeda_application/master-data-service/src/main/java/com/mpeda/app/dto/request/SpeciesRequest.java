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

    @Schema(description = "* [REQUIRED] FAO 3-alpha species identification code (e.g., YFT, SKJ, BET; max 20 chars)", example = "YFT", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "FAO Code is required")
    @Size(max = 20, message = "FAO Code must not exceed 20 characters")
    private String faocode;

    @Schema(description = "* [REQUIRED] Standard international common commercial name (max 200 chars)", example = "Yellowfin Tuna", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Common name is required")
    @Size(max = 200, message = "Common name must not exceed 200 characters")
    private String commonName;

    @Schema(description = "* [REQUIRED] Full binomial taxonomic scientific name (max 250 chars)", example = "Thunnus albacares", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Scientific name is required")
    @Size(max = 250, message = "Scientific name must not exceed 250 characters")
    private String scientificName;

    @Schema(description = "* [REQUIRED] Flag indicating whether species is active in trade operations (defaults to true)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
