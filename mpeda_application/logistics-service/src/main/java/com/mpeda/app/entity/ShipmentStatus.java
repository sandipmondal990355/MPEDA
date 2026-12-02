package com.mpeda.app.entity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of a shipment: CREATED -> DISPATCHED -> IN_TRANSIT -> ARRIVED -> RECEIVED (or CANCELLED)")
public enum ShipmentStatus {
    CREATED, DISPATCHED, IN_TRANSIT, ARRIVED, RECEIVED, CANCELLED
}
