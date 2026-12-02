package com.mpeda.app.dto.request;

import com.mpeda.app.entity.enums.GeneralStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating a fish presentation")
public class PresentationRequest {

    @Schema(description = "* [REQUIRED] Name of the fish presentation (max 150 chars)", example = "Whole", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Presentation name is required")
    @Size(max = 150, message = "Presentation name must not exceed 150 characters")
    private String presentationName;

    @Schema(description = "[OPTIONAL] Presentation status (Allowed: ACTIVE, INACTIVE; defaults to ACTIVE on create, unchanged on update if omitted)", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE"}, requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private GeneralStatus status;
}
