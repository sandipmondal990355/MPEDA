package com.mpeda.app.dto;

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
public class ReconciliationResponse {
    private UUID id;
    private OffsetDateTime runAt;
    private OffsetDateTime dateFrom;
    private OffsetDateTime dateTo;
    private int recordsChecked;
    private int mismatches;
    private List<Mismatch> details;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Mismatch {
        private UUID submissionId;
        private String externalReference;
        private String localStatus;
        private String externalStatus;
    }
}