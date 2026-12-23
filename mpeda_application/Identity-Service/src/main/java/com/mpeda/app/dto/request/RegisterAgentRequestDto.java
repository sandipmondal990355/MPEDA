package com.mpeda.app.dto.request;

import com.mpeda.app.enums.AppLanguage;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for an Exporter to link an existing Agent (via agentId) or register a new Agent.")
public record RegisterAgentRequestDto(
        @Schema(description = "[OPTIONAL] Existing Agent identifier (UUID or MPEDA-MOB-AG-... userId). When provided, validates and links that existing Agent; when omitted, creates a new Agent user.", requiredMode = Schema.RequiredMode.NOT_REQUIRED, example = "MPEDA-MOB-AG-2026-72158")
        @Size(max = 100, message = "agentId cannot exceed 100 characters")
        String agentId,

        @Schema(description = "[REQUIRED when creating new Agent] Agent's first name", example = "Akash")
        @Size(max = 100, message = "First name cannot exceed 100 characters")
        String firstName,

        @Schema(description = "[OPTIONAL] Agent's middle name", example = "")
        @Size(max = 100, message = "Middle name cannot exceed 100 characters")
        String middleName,

        @Schema(description = "[REQUIRED when creating new Agent] Agent's last name", example = "Kamble")
        @Size(max = 100, message = "Last name cannot exceed 100 characters")
        String lastName,

        @Schema(description = "[REQUIRED when creating new Agent] Agent's 10-digit mobile number", example = "9876543210")
        @Pattern(regexp = "^$|^[0-9]{10}$", message = "Mobile number must be a valid 10-digit number")
        String mobileNumber,

        @Schema(description = "[OPTIONAL] Agent's email address", example = "agent@example.com")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email cannot exceed 100 characters")
        String email,

        @Schema(description = "[OPTIONAL] Agent's home port UUID", example = "46252953-5aab-46d4-a57f-99a121b25481")
        @Size(max = 100, message = "Home port cannot exceed 100 characters")
        String homePort,

        @Schema(description = "[OPTIONAL] Preferred language (Defaults to ENGLISH)", example = "ENGLISH")
        AppLanguage language
) {}
