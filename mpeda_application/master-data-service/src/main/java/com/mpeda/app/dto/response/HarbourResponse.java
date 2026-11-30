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
public class HarbourResponse {
    private UUID id;
    private String code;
    private String name;
    private String state;
    private String country;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Boolean active;
}
