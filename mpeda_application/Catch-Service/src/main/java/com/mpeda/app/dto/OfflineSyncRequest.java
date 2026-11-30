package com.mpeda.app.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfflineSyncRequest {
    @NotBlank
    @Size(max = 100)
    private String clientTransactionId;
    @NotBlank @Size(max = 100)
    private String deviceId;

    /** Each record has the same shape as POST /api/v1/catches. */
    @NotEmpty
    @Size(max = 200)
    private List<@Valid CreateCatchRequest> records;
}