package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.HaulStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HaulResponse {
    private UUID id;
    private String name;
    private UUID tripId;
    private String haulNo;
    private UUID gearId;
    private String gearName;
    private OffsetDateTime startedAt;
    private OffsetDateTime endedAt;
    private String areaCode;
    private HaulStatus status;
}
