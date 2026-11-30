package com.mpeda.app.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceValueResponse {
    private UUID id;
    private String type;
    private String code;
    private String label;
    private Integer sortOrder;
    private Boolean active;
}
