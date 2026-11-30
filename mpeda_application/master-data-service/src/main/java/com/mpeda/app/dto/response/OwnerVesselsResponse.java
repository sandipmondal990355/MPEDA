package com.mpeda.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Owner details (from the CAPTAIN token) and signature document once, plus the paged vessel list. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OwnerVesselsResponse {
    private VesselOwnerDto owner;

    /** The owner's document from Document-Service (resourceId = vesselId); null if none found. */
    private VesselDocumentDto signatureDocument;

    private PagedResponse<OwnerVesselSummaryResponse> vessels;
}

