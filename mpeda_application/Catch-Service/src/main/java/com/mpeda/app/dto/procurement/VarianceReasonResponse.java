package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Schema(description = "Weight variance reason option for frontend dropdown.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VarianceReasonResponse {

    @Schema(description = "Unique variance reason UUID", example = "44444444-4444-4444-4444-444444444444")
    private UUID id;

    @Schema(description = "Human-readable variance reason", example = "Moisture / ice loss")
    private String reason;
}
