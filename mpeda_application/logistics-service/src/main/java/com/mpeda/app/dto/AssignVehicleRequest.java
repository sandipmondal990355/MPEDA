package com.mpeda.app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AssignVehicleRequest(
        @NotNull UUID vehicleId,
        @Size(max = 200) String driverName,
        @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "must be 10-15 digits, optional leading +") String driverMobile) {
}
