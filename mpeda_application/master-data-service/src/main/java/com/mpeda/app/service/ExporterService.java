package com.mpeda.app.service;

import com.mpeda.app.dto.request.ExporterRequest;
import com.mpeda.app.dto.response.ExporterResponse;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.entity.enums.GeneralStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ExporterService {
    PagedResponse<ExporterResponse> listExporters(String search, GeneralStatus status, Pageable pageable);
    ExporterResponse createExporter(ExporterRequest request);
    ExporterResponse updateExporter(UUID id, ExporterRequest request);
    ExporterResponse getExporterById(UUID id);
}
