package com.mpeda.app.sevice;

import com.mpeda.app.dto.procurement.VarianceReasonResponse;

import java.util.List;

public interface VarianceReasonService {

    List<VarianceReasonResponse> getAllReasons();
}
