package com.mpeda.app.dto.lot;

import com.mpeda.app.dto.CatchQuantityRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateLotRequest {
    @NotNull
    private UUID landingId;

    @NotBlank
    @Size(max = 80)
    private String lotNo;

    @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
    private BigDecimal quantity;

    @Size(max = 20)
    private String unit;

    /** Optional. When omitted the lot is auto-allocated from the landing, oldest catch first. */
    @Size(max = 100)
    private List<@Valid CatchQuantityRequest> items;
}
