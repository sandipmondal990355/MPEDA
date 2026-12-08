package com.mpeda.app.sevice;

import com.mpeda.app.dto.catchlot.CatchLotResponse;
import com.mpeda.app.dto.catchlot.CreateCatchLotRequest;
import com.mpeda.app.dto.catchlot.TripCatchLotsResponse;

import java.util.List;
import java.util.UUID;

public interface CatchLotService {

    List<CatchLotResponse> generateCatchLots(List<CreateCatchLotRequest> requests);

    TripCatchLotsResponse getLotsByTripId(UUID tripId, UUID agentId);
}
