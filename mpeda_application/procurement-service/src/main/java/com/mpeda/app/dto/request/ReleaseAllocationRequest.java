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
@Schema(description = "Optional request payload when releasing an allocation")
public class ReleaseAllocationRequest {

    @Schema(description = "Reason for releasing the reservation", example = "Order cancelled by buyer")
    private String reason;
}
