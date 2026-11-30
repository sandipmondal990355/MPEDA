package com.mpeda.app.dto.landing;

import com.mpeda.app.enums.LandingStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLandingRequest {
    private UUID landingCentreId;
    private OffsetDateTime landedAt;

    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    /** OPEN -> CLOSED or REJECTED. */
    private LandingStatus status;
}