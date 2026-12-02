package com.mpeda.app.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Optional request payload when releasing a reserved lot allocation back to available inventory.")
public class ReleaseAllocationRequest {

    @Schema(description = "[OPTIONAL] Reason for releasing the reservation", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "Order cancelled by buyer")
    private String reason;
}
