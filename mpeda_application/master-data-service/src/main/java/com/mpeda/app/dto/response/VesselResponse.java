package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.VesselStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VesselResponse {
    private UUID id;
    private String registrationNo;
    private String name;
    private String imoNo;
    private UUID ownerId;
    private String flagCountry;
    private String licenseNo;
    private String size;
    private VesselStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private String callSign;
//    private String fishingGear;
    private String homePort;
    private String address;
    private List<UUID> fishingGear;
}
