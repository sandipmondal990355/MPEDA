package com.mpeda.app.dto.lot;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.enums.LotStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLotRequest {
    @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Size(max = 20)
    private String unit;

    /** CREATED -> AVAILABLE or CLOSED, AVAILABLE -> CLOSED. */
    private LotStatus status;

    @Size(max = 100)
    private List<@Valid CatchQuantityRequest> items;
}
