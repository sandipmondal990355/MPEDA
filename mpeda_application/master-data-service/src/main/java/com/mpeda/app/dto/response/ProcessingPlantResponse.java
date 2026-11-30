package com.mpeda.app.dto.response;

import com.mpeda.app.entity.enums.GeneralStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingPlantResponse {
    private UUID id;
    private String code;
    private String name;
    private String licenseNo;
    private String address;
    private GeneralStatus status;
}
