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

    @Schema(description = "* [REQUIRED] FAO/MPEDA standard fishing gear code (max 40 chars)", example = "GEAR-OT-01", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Gear code is required")
    @Size(max = 40, message = "Gear code must not exceed 40 characters")
    private String code;

    @Schema(description = "* [REQUIRED] Standard commercial fishing gear name (max 150 chars)", example = "Otter Trawl", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Gear name is required")
    @Size(max = 150, message = "Gear name must not exceed 150 characters")
    private String name;

    @Schema(description = "[OPTIONAL] Technical gear specification and fishing method description (max 500 chars)", example = "Bottom trawling net fitted with otter boards used for offshore shrimp and demersal fish catch", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Schema(description = "* [REQUIRED] Active permitted gear status flag (defaults to true)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Active flag must be specified")
    @Builder.Default
    private Boolean active = true;
}
