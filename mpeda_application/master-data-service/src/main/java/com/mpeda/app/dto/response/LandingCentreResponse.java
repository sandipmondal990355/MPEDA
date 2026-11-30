package com.mpeda.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandingCentreResponse {
    private UUID id;
    private UUID harbourId;
    private String harbourName;
    private String code;
    private String name;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Boolean active;
}
