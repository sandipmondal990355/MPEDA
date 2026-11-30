package com.mpeda.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebhookRequest {

    @NotBlank
    @Size(max = 150)
    private String externalReference;

    @NotBlank
    @Size(max = 80)
    private String status;

    @Size(max = 1000)
    private String message;
}