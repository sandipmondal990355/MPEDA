package com.mpeda.app.dto;

import com.mpeda.app.enums.CatchStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Schema(description = "Search filter criteria for querying catch records.")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchSearchCriteria {

    @Schema(description = "[OPTIONAL] Filter by fishing trip UUID", example = "11111111-1111-1111-1111-111111111111")
    private UUID tripId;

    @Schema(description = "[OPTIONAL] Filter by fishing haul UUID", example = "33333333-3333-3333-3333-333333333333")
    private UUID haulId;

    @Schema(description = "[OPTIONAL] Filter by marine species UUID", example = "22222222-2222-2222-2222-222222222222")
    private UUID speciesId;

    @Schema(
            description = "[OPTIONAL] Filter by catch status (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)",
            example = "SUBMITTED",
            implementation = CatchStatus.class
    )
    private CatchStatus status;
}