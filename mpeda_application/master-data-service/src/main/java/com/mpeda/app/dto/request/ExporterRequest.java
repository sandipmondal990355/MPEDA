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

    @Schema(description = "Unique MPEDA Exporter registration code", example = "EXP-IND-2026-0042")
    @NotBlank(message = "Exporter code is required")
    @Size(max = 50, message = "Exporter code must not exceed 50 characters")
    private String code;

    @Schema(description = "Registered commercial entity name of exporter", example = "Bay Bengal Marine Exports Pvt Ltd")
    @NotBlank(message = "Exporter name is required")
    @Size(max = 250, message = "Exporter name must not exceed 250 characters")
    private String name;

    @Schema(description = "Official MPEDA / EIA export license number", example = "MPEDA/EXP/2026/8941")
    @Size(max = 100, message = "License number must not exceed 100 characters")
    private String licenseNo;

    @Schema(description = "Registered corporate/operational address", example = "Plot 12, Fisheries Harbour Road, Kochi, Kerala - 682005")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Schema(description = "Operating lifecycle status of the exporter", example = "ACTIVE")
    @NotNull(message = "Status must be specified")
    @Builder.Default
    private GeneralStatus status = GeneralStatus.ACTIVE;
}
