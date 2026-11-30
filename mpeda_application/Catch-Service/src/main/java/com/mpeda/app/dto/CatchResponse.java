//package com.mpeda.app.dto;
//
//import com.mpeda.app.enums.CatchStatus;
//import lombok.AllArgsConstructor;
//import lombok.Builder;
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
//@Builder
//@NoArgsConstructor
//@AllArgsConstructor
//public class CatchResponse {
//
//    private UUID id;
//    private String catchNo;
//    private UUID tripId;
//    private UUID haulId;
//    private UUID speciesId;
//    private BigDecimal quantity;
//    private String unit;
//    private Integer totalBox;
//    private BigDecimal estimatedBoxWeight;
//    private String presentation;
//    private String fishingAreaCode;
//    private LocalDate catchDate;
//    private OffsetDateTime caughtAt;
//    private List<UUID> fishingGear;
//    private CatchStatus status;
//    private String clientTransactionId;
//    private OffsetDateTime createdAt;
//
//    /** Catch location. Filled by create/get/submit, null in search results. */
//    private BigDecimal latitude;
//    private BigDecimal longitude;
//}

package com.mpeda.app.dto;

import com.mpeda.app.enums.CatchStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatchResponse {

    private UUID id;
    private String catchNo;
    private UUID tripId;
    private UUID haulId;
    private UUID speciesId;
    private String speciesName;
    private BigDecimal quantity;
    private String unit;
    private Integer totalBox;
    private BigDecimal estimatedBoxWeight;
    private String presentation;
    private String fishingAreaCode;
    private LocalDate catchDate;
    private OffsetDateTime caughtAt;
    private List<UUID> fishingGear;
    private CatchStatus status;
    private String clientTransactionId;
    private OffsetDateTime createdAt;

    private BigDecimal latitude;
    private BigDecimal longitude;
}