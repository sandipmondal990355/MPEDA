package com.mpeda.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationRequest {

    @NotNull
    private OffsetDateTime dateFrom;

    @NotNull
    private OffsetDateTime dateTo;
}