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
@Schema(description = "Request payload for creating or updating fishing gear classifications")
public class FishingGearRequest {

    @Schema(description = "FAO/MPEDA standard fishing gear code", example = "GEAR-OT-01")
    @NotBlank(message = "Gear code is required")
    @Size(max = 40, message = "Gear code must not exceed 40 characters")
    private String code;

    @Schema(description = "Standard commercial fishing gear name", example = "Otter Trawl")
    @NotBlank(message = "Gear name is required")
    @Size(max = 150, message = "Gear name must not exceed 150 characters")
    private String name;

    @Schema(description = "Technical gear specification and fishing method description", example = "Bottom trawling net fitted with otter boards used for offshore shrimp and demersal fish catch")
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Schema(description = "Active permitted gear status", example = "true")
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
