package com.mpeda.app.dto.landing;

import com.mpeda.app.enums.LandingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload to update landing metadata and/or transition status. At least one field must be provided.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLandingRequest {
    @Schema(
            description = "[OPTIONAL] Updated landing centre UUID (editable only when landing is OPEN)",
            example = "77777777-7777-7777-7777-777777777777",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private UUID landingCentreId;

    @Schema(
            description = "[OPTIONAL] Updated landing timestamp (editable only when landing is OPEN)",
            example = "2026-04-16T09:15:00Z",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private OffsetDateTime landedAt;

    @Schema(
            description = "[CONDITIONAL] Updated GPS latitude (-90 to 90). Must be provided together with longitude (editable only when OPEN).",
            example = "9.9390930",
            minimum = "-90",
            maximum = "90",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "[CONDITIONAL] Updated GPS longitude (-180 to 180). Must be provided together with latitude (editable only when OPEN).",
            example = "76.2602200",
            minimum = "-180",
            maximum = "180",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    /** OPEN -> CLOSED or REJECTED. */
    @Schema(
            description = "[OPTIONAL] Target landing status transition. Allowed transitions: OPEN -> CLOSED (requires at least one item) or OPEN -> REJECTED.",
            example = "CLOSED",
            implementation = LandingStatus.class,
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LandingStatus status;
}