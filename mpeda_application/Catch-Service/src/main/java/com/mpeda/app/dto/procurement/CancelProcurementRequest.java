package com.mpeda.app.dto.procurement;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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

    @ArraySchema(
            arraySchema = @Schema(
                    description = "[OPTIONAL] List of reasons stored in procurement_cancellations (defaults to the procurement's existing reasons if omitted)",
                    example = "[\"Moisture / ice loss\", \"Buyer backed out\"]",
                    requiredMode = Schema.RequiredMode.NOT_REQUIRED
            ),
            schema = @Schema(description = "Reason item", example = "Buyer backed out")
    )
    @Size(max = 50)
    private List<@NotBlank @Size(max = 500) String> reasons;
}
