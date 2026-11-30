package com.mpeda.app.dto;

import com.mpeda.app.enums.HaulStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
public class HaulResponse {

    public HaulResponse() {
    }

    public HaulResponse(UUID id, UUID tripId, String haulNo, UUID gearId, OffsetDateTime startedAt, OffsetDateTime endedAt, String areaCode, HaulStatus status) {
        this.id = id;
        this.tripId = tripId;
        this.haulNo = haulNo;
        this.gearId = gearId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.areaCode = areaCode;
        this.status = status;
    }

    private UUID id;
    private UUID tripId;
    private String haulNo;
    private UUID gearId;
    private OffsetDateTime startedAt;
    private OffsetDateTime endedAt;
    private String areaCode;
    private HaulStatus status;
}