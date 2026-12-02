package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Summary and mismatch details of a status reconciliation run between local submissions and external MPEDA status history")
public class ReconciliationResponse {

    @Schema(description = "Unique reconciliation run UUID", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Timestamp when the reconciliation run was executed", example = "2026-04-30T18:00:00Z")
    private OffsetDateTime runAt;

    @Schema(description = "Start of the reconciled submission creation window", example = "2026-04-01T00:00:00Z")
    private OffsetDateTime dateFrom;

    @Schema(description = "End of the reconciled submission creation window", example = "2026-04-30T23:59:59Z")
    private OffsetDateTime dateTo;

    @Schema(description = "Total number of submissions with an external reference checked in the window", example = "142")
    private int recordsChecked;

    @Schema(description = "Number of records whose local status differs from the mapped latest external status", example = "1")
    private int mismatches;

    @ArraySchema(
            arraySchema = @Schema(description = "Detailed list of mismatched submissions"),
            schema = @Schema(implementation = Mismatch.class)
    )
    private List<Mismatch> details;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(description = "Individual submission whose local status diverges from its latest external MPEDA status")
    public static class Mismatch {

        @Schema(description = "Submission UUID", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        private UUID submissionId;

        @Schema(description = "External MPEDA reference number", example = "MPEDA-EXT-2026-000482")
        private String externalReference;

        @Schema(description = "Local submission status recorded in the database", example = "SUBMITTED")
        private String localStatus;

        @Schema(description = "Latest external status reported by MPEDA", example = "ACKNOWLEDGED")
        private String externalStatus;
    }
}