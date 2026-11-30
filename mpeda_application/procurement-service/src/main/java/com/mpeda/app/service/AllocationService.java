package com.mpeda.app.service;

import com.mpeda.app.dto.request.ReleaseAllocationRequest;
import com.mpeda.app.dto.request.ReserveAllocationRequest;
import com.mpeda.app.dto.response.AllocationResponse;

import java.util.UUID;

public interface AllocationService {

    AllocationResponse reserveAllocation(ReserveAllocationRequest request);

    AllocationResponse confirmAllocation(UUID id);

    AllocationResponse releaseAllocation(UUID id, ReleaseAllocationRequest request);

    AllocationResponse getAllocationById(UUID id);
}
