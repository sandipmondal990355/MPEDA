package com.mpeda.app.dto;

import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.lot.LotResponse;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "End-to-end seafood traceability chain linking a commercial Lot back to its Landing event and source Catch records.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceabilityResponse {
    @Schema(description = "Commercial lot details and lot-item allocations")
    private LotResponse lot;

    @Schema(description = "Parent landing event and landing items from which the lot was created")
    private LandingResponse landing;

    @ArraySchema(
            arraySchema = @Schema(description = "Source catch records sorted chronologically by caughtAt and createdAt"),
            schema = @Schema(implementation = CatchResponse.class)
    )
    private List<CatchResponse> catches;
}