package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of a vessel trip: DRAFT (planned), ACTIVE (at sea), ARRIVED (landed at port), CLOSED (completed/reconciled), CANCELLED")
public enum TripStatus {

    DRAFT,
    ACTIVE,
    ARRIVED,
    CLOSED,
    CANCELLED

}