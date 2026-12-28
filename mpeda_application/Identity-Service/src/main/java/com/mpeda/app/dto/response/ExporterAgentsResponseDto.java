package com.mpeda.app.dto.response;

import com.mpeda.app.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Response containing exporter details and the list of active agents mapped under the exporter")
public record ExporterAgentsResponseDto(
        @Schema(description = "Exporter UUID", example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808")
        UUID exporterId,

        @Schema(description = "Exporter profile summary")
        ExporterSummaryDto exporter,

        @Schema(description = "Total number of active agents mapped under the exporter", example = "2")
        int totalAgents,

        @ArraySchema(
                arraySchema = @Schema(description = "List of active agents mapped under the exporter"),
                schema = @Schema(implementation = AgentSummaryDto.class)
        )
        List<AgentSummaryDto> agents
) {
    @Schema(description = "Exporter profile summary")
    public record ExporterSummaryDto(
            @Schema(description = "Exporter UUID", example = "e2f82ea2-5a56-40df-9214-b6ddbfa32808")
            UUID id,

            @Schema(description = "Unique system user ID", example = "MPEDA-MOB-EX-2026-56708")
            String userId,

            @Schema(description = "First name", example = "Mkaur")
            String firstName,

            @Schema(description = "Last name", example = "Kaur")
            String lastName,

            @Schema(description = "Full name", example = "Mkaur Kaur")
            String fullName,

            @Schema(description = "Mobile number", example = "8218603511")
            String mobileNumber,

            @Schema(description = "Email address", example = "vikram.exporter@example.com")
            String email,

            @Schema(description = "Account status", example = "ACTIVE")
            UserStatus status,

            @Schema(description = "Primary role", example = "EXPORTER")
            String role,

            @ArraySchema(
                    arraySchema = @Schema(description = "Assigned roles", example = "[\"EXPORTER\"]"),
                    schema = @Schema(description = "Role name", example = "EXPORTER")
            )
            Set<String> roles
    ) {
    }

    @Schema(description = "Agent summary")
    public record AgentSummaryDto(
            @Schema(description = "Agent UUID", example = "7857d8f5-861e-492e-a065-55360c5c6263")
            UUID id,

            @Schema(description = "Unique system user ID", example = "MPEDA-MOB-AG-2026-40123")
            String userId,

            @Schema(description = "Full name", example = "Rohan Patil")
            String fullName,

            @Schema(description = "Account status", example = "ACTIVE")
            UserStatus status
    ) {
    }
}
