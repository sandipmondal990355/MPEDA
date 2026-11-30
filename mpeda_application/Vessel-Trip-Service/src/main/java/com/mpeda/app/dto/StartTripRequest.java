package com.mpeda.app.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data @NoArgsConstructor @AllArgsConstructor
public class StartTripRequest {
    @NotNull
    private UUID vesselId;
    @NotNull
    private UUID masterUserId;
    @NotBlank @Size(max = 150)
    private String captainName;
    @NotNull
    private UUID departurePortId;
    @NotNull
    private OffsetDateTime departureAt;
    @NotNull
    private LocalTime departureTime;
    @NotNull
    private OffsetDateTime expectedReturnAt;
    @NotNull @Min(1) @Max(500)
    private Integer crewMemberSize;
    @NotNull @DecimalMin("-90")  @DecimalMax("90")
    private BigDecimal latitude;
    @NotNull @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}