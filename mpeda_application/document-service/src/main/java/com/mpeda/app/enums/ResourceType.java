package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Calling MPEDA microservice / resource module type (IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE)")
public enum ResourceType {
    IDENTITY_SERVICE,
    VESSEL_SERVICE,
    CATCH_SERVICE,
    LOGISTICS_SERVICE,
    MASTER_DATA_SERVICE
}
