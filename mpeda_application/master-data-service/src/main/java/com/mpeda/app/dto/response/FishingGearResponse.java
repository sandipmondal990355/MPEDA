package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Fishing gear classification master record response")
public class FishingGearResponse {
    @Schema(description = "Unique identifier of the fishing gear", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "FAO/MPEDA standard fishing gear code", example = "GEAR-OT-01")
    private String code;

    @Schema(description = "Standard commercial fishing gear name", example = "Otter Trawl")
    private String name;

    @Schema(description = "Technical gear specification and fishing method description", example = "Bottom trawling net fitted with otter boards")
    private String description;

    @Schema(description = "Active permitted gear status flag", example = "true")
    private Boolean active;
}
