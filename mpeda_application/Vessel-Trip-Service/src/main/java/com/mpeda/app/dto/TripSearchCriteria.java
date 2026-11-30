package com.mpeda.app.dto;

import com.mpeda.app.enums.TripStatus;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Service-level search filter; the controller builds it from query params. */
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

    private UUID vesselId;
    private TripStatus status;
    private OffsetDateTime dateFrom;
    private OffsetDateTime dateTo;
}