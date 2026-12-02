package com.mpeda.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Request payload for assigning a transport vehicle and driver to a CREATED shipment")
public record AssignVehicleRequest(
        @Schema(description = "* [REQUIRED] UUID of the registered transport vehicle",
                example = "33333333-3333-3333-3333-333333333333",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull UUID vehicleId,

        @Schema(description = "[OPTIONAL] Full name of the vehicle driver (max 200 characters)",
                example = "Rajan Nair",
                maxLength = 200,
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Size(max = 200) String driverName,

        @Schema(description = "[OPTIONAL] Driver contact mobile number (10-15 digits, optional leading '+')",
                example = "+919876543210",
                pattern = "^\\+?[0-9]{10,15}$",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "must be 10-15 digits, optional leading +") String driverMobile) {
}
