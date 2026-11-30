package com.mpeda.app.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
public class GpsPointRequest {

    public GpsPointRequest() {
    }

    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    @NotNull
    private OffsetDateTime capturedAt;

    @DecimalMin("0")
    private BigDecimal accuracyMeters;
}