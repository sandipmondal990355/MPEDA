package com.mpeda.app.dto.logistics;

import com.mpeda.app.enums.LogisticsLotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Catch lot entry with its per-lot logistics status")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsLotItem {

    @Schema(description = "Catch lot ID", example = "LOT-20261209-301DA56D", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "lotId is required")
    private String lotId;

    @Schema(description = "Per-lot logistics status (defaults to IN_TRANSIT)", example = "IN_TRANSIT", implementation = LogisticsLotStatus.class)
    private LogisticsLotStatus status;
}
