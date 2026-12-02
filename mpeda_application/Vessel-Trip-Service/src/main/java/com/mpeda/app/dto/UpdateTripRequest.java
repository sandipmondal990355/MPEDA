package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Schema(description = "Request payload to update editable metadata on an open/active trip (at least one field is required)")
@Data
public class UpdateTripRequest {

    public UpdateTripRequest() {
    }

    @Schema(
            description = "[CONDITIONAL] Updated planned arrival timestamp (ISO-8601 date-time; must not be before departure). At least one field must be supplied.",
            example = "2026-10-18T12:00:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime plannedArrivalAt;

    @Schema(
            description = "[CONDITIONAL] Updated fishing area/zone code (max 50 chars). At least one field must be supplied.",
            example = "FAO-51-KL",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            maxLength = 50
    )
    @Size(max = 50)
    private String fishingArea;

    @Schema(
            description = "[CONDITIONAL] Free-text operational notes (max 2000 chars). At least one field must be supplied.",
            example = "Extended trip due to weather advisory",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            maxLength = 2000
    )
    @Size(max = 2000)
    private String notes;
}