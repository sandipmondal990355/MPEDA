package com.mpeda.app.dto;

import com.mpeda.app.enums.CatchStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatchSearchCriteria {

    private UUID tripId;
    private UUID haulId;
    private UUID speciesId;
    private CatchStatus status;
}