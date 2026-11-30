package com.mpeda.app.service;

import com.mpeda.app.dto.request.ReferenceValueRequest;
import com.mpeda.app.dto.response.ReferenceValueResponse;

import java.util.List;
import java.util.UUID;

public interface ReferenceValueService {
    List<ReferenceValueResponse> getReferenceValues(String type, Boolean active);
    ReferenceValueResponse createReferenceValue(ReferenceValueRequest request);
    ReferenceValueResponse updateReferenceValue(UUID id, ReferenceValueRequest request);
    ReferenceValueResponse getReferenceValueById(UUID id);
}
