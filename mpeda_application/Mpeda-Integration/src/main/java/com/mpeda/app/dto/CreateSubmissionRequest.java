package com.mpeda.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateSubmissionRequest {



    @NotBlank
    @Size(max = 60)
    private String entityType;

    @NotNull
    private UUID entityId;

    @NotBlank
    @Size(max = 1000)
    private String payloadReference;

    @NotBlank
    @Size(max = 120)
    private String idempotencyKey;
}
