//package com.mpeda.app.dto;
//
//import jakarta.validation.constraints.*;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.math.BigDecimal;
//import java.util.UUID;
//
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//public class CatchItemRequest {
//
//    @NotNull
//    private UUID speciesId;
//
//    @NotNull
//    @DecimalMin("0.001")
//    @Digits(integer = 11, fraction = 3)
//    private BigDecimal quantity;
//
//    /** Defaults to KG when blank. */
//    @Size(max = 20)
//    private String unit;
//}


package com.mpeda.app.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchItemRequest {

    @NotNull
    private UUID speciesId;

    @NotNull
    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    /** Defaults to KG when blank. */
    @Size(max = 20)
    private String unit;

    private UUID haulId;

    @Min(1)
    private Integer totalBox;

    @DecimalMin("0.001")
    @Digits(integer = 11, fraction = 3)
    private BigDecimal estimatedBoxWeight;

    @Size(max = 100)
    private String presentation;

    private OffsetDateTime caughtAt;

    @Size(max = 50)
    private String fishingAreaCode;

    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    private BigDecimal latitude;

    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    private BigDecimal longitude;

    /** IDs of fishing gears selected from the gear master. */
    private List<UUID> fishingGear;
}