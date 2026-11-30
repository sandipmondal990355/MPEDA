package com.mpeda.app.service;

import com.mpeda.app.dto.request.SpeciesRequest;
import com.mpeda.app.dto.response.PagedResponse;
import com.mpeda.app.dto.response.SpeciesResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface SpeciesService {
    PagedResponse<SpeciesResponse> searchSpecies(String search, Boolean active, Pageable pageable);
    SpeciesResponse createSpecies(SpeciesRequest request);
    SpeciesResponse updateSpecies(UUID id, SpeciesRequest request);
    SpeciesResponse getSpeciesById(UUID id);
    void deleteSpecies(UUID id);
}
