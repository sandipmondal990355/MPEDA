package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Fish presentation master record response")
public class PresentationResponse {
    @Schema(description = "Unique identifier of the presentation", example = "9ba85f64-5717-4562-b3fc-2c963f66afa1")
    private UUID id;

    @Schema(description = "Auto-generated presentation number", example = "PRSN-01")
    private String presentationNo;

    @Schema(description = "Name of the fish presentation", example = "Whole")
    private String presentationName;

    @Schema(description = "Presentation status (ACTIVE, INACTIVE)", example = "ACTIVE")
    private GeneralStatus status;

    @Schema(description = "Record creation timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime createdAt;

    @Schema(description = "Record last update timestamp in ISO-8601 format", example = "2026-11-01T10:00:00+05:30")
    private OffsetDateTime updatedAt;
}