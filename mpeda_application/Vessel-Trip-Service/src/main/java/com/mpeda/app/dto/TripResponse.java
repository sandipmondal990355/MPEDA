package com.mpeda.app.dto;

import com.mpeda.app.enums.TripStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
public class TripResponse {

    public TripResponse() {
    }

    public TripResponse(UUID id, String tripNo, UUID vesselId, UUID masterUserId,String captainName, UUID departurePortId, OffsetDateTime departureAt, OffsetDateTime arrivalAt, TripStatus status, String fishingAreaCode, OffsetDateTime createdAt, OffsetDateTime updatedAt, OffsetDateTime expectedReturnAt, LocalTime departureTime, Integer crewMemberSize, BigDecimal departureLatitude, BigDecimal departureLongitude, BigDecimal arrivalLatitude, BigDecimal arrivalLongitude) {
        this.id = id;
        this.tripNo = tripNo;
        this.vesselId = vesselId;
        this.masterUserId = masterUserId;
        this.captainName = captainName;
        this.departurePortId = departurePortId;
        this.departureAt = departureAt;
        this.arrivalAt = arrivalAt;
        this.status = status;
        this.fishingAreaCode = fishingAreaCode;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.expectedReturnAt = expectedReturnAt;
        this.departureTime = departureTime;
        this.crewMemberSize = crewMemberSize;
        this.departureLatitude = departureLatitude;
        this.departureLongitude = departureLongitude;
        this.arrivalLatitude = arrivalLatitude;
        this.arrivalLongitude = arrivalLongitude;
    }

    private UUID id;
    private String tripNo;
    private UUID vesselId;
    private UUID masterUserId;
    private String captainName;
    private UUID departurePortId;
    private OffsetDateTime departureAt;
    private OffsetDateTime arrivalAt;
    private TripStatus status;
    private String fishingAreaCode;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime expectedReturnAt;
    private LocalTime departureTime;
    private Integer crewMemberSize;
    private BigDecimal departureLatitude;
    private BigDecimal departureLongitude;
    private BigDecimal arrivalLatitude;
    private BigDecimal arrivalLongitude;
}