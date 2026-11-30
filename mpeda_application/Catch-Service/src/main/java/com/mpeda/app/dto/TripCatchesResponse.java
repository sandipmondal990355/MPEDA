package com.mpeda.app.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripCatchesResponse {

    private UUID tripId;
    private int totalRecords;
    private BigDecimal totalQuantity;
    private List<CatchResponse> speciesDetails;
}
