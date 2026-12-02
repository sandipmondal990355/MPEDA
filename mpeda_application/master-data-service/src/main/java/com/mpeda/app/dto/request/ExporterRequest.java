package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import com.mpeda.app.entity.enums.GeneralStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating seafood exporter entities")
public class ExporterRequest {

    @Schema(description = "* [REQUIRED] Unique MPEDA exporter registration code (max 50 chars)", example = "EXP-IND-2026-0042", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Exporter code is required")
    @Size(max = 50, message = "Exporter code must not exceed 50 characters")
    private String code;

    @Schema(description = "* [REQUIRED] Registered commercial entity name of the exporter (max 250 chars)", example = "Bay Bengal Marine Exports Pvt Ltd", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Exporter name is required")
    @Size(max = 250, message = "Exporter name must not exceed 250 characters")
    private String name;

    @Schema(description = "[OPTIONAL] Official MPEDA / EIA export license number (max 100 chars)", example = "MPEDA/EXP/2026/8941", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "[OPTIONAL] Registered corporate or operational address (max 500 chars)", example = "Plot 12, Fisheries Harbour Road, Kochi, Kerala - 682005", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "* [REQUIRED] Operating lifecycle status of the exporter (Allowed: ACTIVE, INACTIVE; defaults to ACTIVE)", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"}, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Status must be specified")
    @Builder.Default
    private GeneralStatus status = GeneralStatus.ACTIVE;
}
