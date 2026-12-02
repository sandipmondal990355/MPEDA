package com.mpeda.app.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Owner details (from the CAPTAIN token) and signature document once, plus the paged vessel list. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Owner details, owner signature document, and paginated list of vessels without an active trip")
public class OwnerVesselsResponse {
    @Schema(description = "Vessel owner profile resolved from CAPTAIN JWT token claims (null if claims absent)")
    private VesselOwnerDto owner;

    /** The owner's document from Document-Service (resourceId = vesselId); null if none found. */
    @Schema(description = "Owner signature document (OWNER_SIGNATURE) fetched from Document-Service by vesselId; null if none found")
    private VesselDocumentDto signatureDocument;

    @Schema(description = "Paginated list of the owner's eligible vessels without an ACTIVE trip")
    private PagedResponse<OwnerVesselSummaryResponse> vessels;
}

