package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PresentationResponse {
    private UUID id;
    private String presentationNo;
    private String presentationName;
    private GeneralStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}