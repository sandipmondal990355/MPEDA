package com.mpeda.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
public class CreateHaulRequest {

    public CreateHaulRequest() {
    }

    @NotBlank
    @Size(max = 50)
    private String haulNo;

    private UUID gearId;

    @NotNull
    private OffsetDateTime startedAt;

    @Size(max = 50)
    private String areaCode;
}