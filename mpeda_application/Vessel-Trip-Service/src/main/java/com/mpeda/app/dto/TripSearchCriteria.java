package com.mpeda.app.dto;

import com.mpeda.app.enums.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Service-level search filter; the controller builds it from query params. */
@Schema(description = "Filter criteria used when searching vessel trips")
@Data
public class TripSearchCriteria {

    public TripSearchCriteria() {
    }

    public TripSearchCriteria(UUID vesselId, TripStatus status, OffsetDateTime dateFrom, OffsetDateTime dateTo) {
        this.vesselId = vesselId;
        this.status = status;
        this.dateFrom = dateFrom;
        this.dateTo = dateTo;
    }

    @Schema(description = "[OPTIONAL] Filter by vessel UUID", example = "7f1c2a90-3b6e-4c1d-9a55-0a1b2c3d4e5f")
    private UUID vesselId;

    @Schema(description = "[OPTIONAL] Filter by trip status (DRAFT, ACTIVE, ARRIVED, CLOSED, CANCELLED)", example = "ACTIVE")
    private TripStatus status;

    @Schema(description = "[OPTIONAL] Lower bound of trip date range (ISO-8601 date-time)", example = "2026-10-01T00:00:00Z")
    private OffsetDateTime dateFrom;

    @Schema(description = "[OPTIONAL] Upper bound of trip date range (ISO-8601 date-time)", example = "2026-10-31T23:59:59Z")
    private OffsetDateTime dateTo;
}