//package com.mpeda.app.dto;
//
//import jakarta.validation.Valid;
//import jakarta.validation.constraints.*;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.time.OffsetDateTime;
//import java.util.List;
//import java.util.UUID;
//
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//public class CreateCatchRequest {
//
//    @NotNull
//    private UUID tripId;
//
//    /** One haul per catch, shared by all species rows. */
//    private UUID haulId;
//
//    private LocalDate catchDate;
//
//    @Min(1)
//    private Integer totalBox;
//
//    @DecimalMin("0.001")
//    @Digits(integer = 11, fraction = 3)
//    private BigDecimal estimatedBoxWeight;
//
//    @Size(max = 100)
//    private String presentation;
//
//    @Size(max = 50)
//    private String fishingAreaCode;
//
//    private OffsetDateTime caughtAt;
//
//    /** IDs of fishing gears selected from the gear master. */
//    private List<UUID> fishingGear;
//
//    /** Offline idempotency key for the whole request (optional). */
//    @Size(max = 60)
//    private String clientTransactionId;
//
//    @NotNull
//    @DecimalMin("-90") @DecimalMax("90")
//    private BigDecimal latitude;
//
//    @NotNull
//    @DecimalMin("-180") @DecimalMax("180")
//    private BigDecimal longitude;
//
//    @NotEmpty
//    @Size(max = 50)
//    private List<@Valid CatchItemRequest> items;
//}

package com.mpeda.app.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateCatchRequest {

    @NotNull
    private UUID tripId;

    private LocalDate catchDate;

    /** Offline idempotency key for the whole request (optional). */
    @Size(max = 60)
    private String clientTransactionId;

    @NotEmpty
    @Size(max = 50)
    private List<@Valid CatchItemRequest> items;
}