package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Seafood exporter master record response")
public class ExporterResponse {
    @Schema(description = "Unique identifier of the exporter", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Unique MPEDA exporter registration code", example = "EXP-IND-2026-0042")
    private String code;

    @Schema(description = "Registered commercial entity name", example = "Bay Bengal Marine Exports Pvt Ltd")
    private String name;

    @Schema(description = "Official MPEDA / EIA export license number", example = "MPEDA/EXP/2026/8941")
    private String licenseNo;

    @Schema(description = "Registered corporate or operational address", example = "Plot 12, Fisheries Harbour Road, Kochi, Kerala - 682005")
    private String address;

    @Schema(description = "Operating lifecycle status (ACTIVE, INACTIVE)", example = "ACTIVE")
    private GeneralStatus status;
}
