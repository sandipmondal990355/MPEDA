package com.mpeda.app.service;

import com.mpeda.app.dto.request.InitializeBalanceRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.QuantityBalanceResponse;
import com.mpeda.app.dto.response.QuantityLedgerResponse;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface QuantityBalanceService {

    List<QuantityBalanceResponse> getQuantityBalances(UUID sourceLotId, String sourceType, UUID sourceId, UUID speciesId);

    QuantityBalanceResponse initializeBalance(InitializeBalanceRequest request);

    PagedResponse<QuantityLedgerResponse> getQuantityLedger(
            UUID sourceLotId,
            OffsetDateTime dateFrom,
            OffsetDateTime dateTo,
            int page,
            int size
    );
}
