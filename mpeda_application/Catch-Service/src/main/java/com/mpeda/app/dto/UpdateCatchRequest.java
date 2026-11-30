package com.mpeda.app.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCatchRequest {

    @NotNull
    private UUID catchId;

    private UUID speciesId;

    private UUID haulId;

    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Size(max = 20)
    private String unit;

    @Min(1)
    private Integer totalBox;

    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal estimatedBoxWeight;

    @Size(max = 100)
    private String presentation;

    @Size(max = 50)
    private String fishingAreaCode;

    private LocalDate catchDate;

    private OffsetDateTime caughtAt;

    /** Omit to keep existing, [] to clear. */
    private List<UUID> fishingGear;

    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;
}