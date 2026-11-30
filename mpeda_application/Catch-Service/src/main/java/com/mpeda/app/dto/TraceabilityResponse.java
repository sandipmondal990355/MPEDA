package com.mpeda.app.dto;

import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.lot.LotResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceabilityResponse {
    private LotResponse lot;
    private LandingResponse landing;
    private List<CatchResponse> catches;
}