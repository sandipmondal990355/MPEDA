package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleResponse {
    private UUID id;
    private String registrationNo;
    private String vehicleType;
    private String ownerName;
    private GeneralStatus status;
}
