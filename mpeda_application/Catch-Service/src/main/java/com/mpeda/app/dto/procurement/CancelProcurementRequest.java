package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Request payload to cancel a reserved procurement and roll back its weight reservation.")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelProcurementRequest {

    @Schema(
            description = "* [REQUIRED] Reason for cancelling the reserved procurement",
            example = "Buyer cancelled reservation before lot confirmation",
            maxLength = 1000,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "cancelledReason is required")
    @Size(max = 1000, message = "cancelledReason must not exceed 1000 characters")
    private String cancelledReason;
}
