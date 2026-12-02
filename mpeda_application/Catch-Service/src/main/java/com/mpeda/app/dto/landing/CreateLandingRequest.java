package com.mpeda.app.dto.landing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Request payload to register a catch landing event for a trip at a landing centre.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateLandingRequest {
    @Schema(
            description = "* [REQUIRED] UUID of the fishing trip being landed",
            example = "11111111-1111-1111-1111-111111111111",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID tripId;

    @Schema(
            description = "* [REQUIRED] UUID of the landing centre / harbour from master data",
            example = "77777777-7777-7777-7777-777777777777",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private UUID landingCentreId;

    @Schema(
            description = "* [REQUIRED] Timestamp when the landing occurred (ISO-8601 with offset). Together with tripId and landingCentreId, acts as idempotency key.",
            example = "2026-04-16T08:00:00Z",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull
    private OffsetDateTime landedAt;

    @Schema(
            description = "[CONDITIONAL] Landing GPS latitude in decimal degrees (-90 to 90). Must be provided together with longitude.",
            example = "9.9390930",
            minimum = "-90",
            maximum = "90",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @Schema(
            description = "[CONDITIONAL] Landing GPS longitude in decimal degrees (-180 to 180). Must be provided together with latitude.",
            example = "76.2602200",
            minimum = "-180",
            maximum = "180",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}
