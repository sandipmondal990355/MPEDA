package com.mpeda.app.sevice.impl;

import com.mpeda.app.dto.procurement.VarianceReasonResponse;
import com.mpeda.app.repository.VarianceReasonRepository;
import com.mpeda.app.sevice.VarianceReasonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VarianceReasonServiceImpl implements VarianceReasonService {

    private final VarianceReasonRepository varianceReasonRepository;

    @Override
    @Transactional(readOnly = true)
    public List<VarianceReasonResponse> getAllReasons() {
        return varianceReasonRepository.findAllByOrderByReasonAsc().stream()
                .map(r -> VarianceReasonResponse.builder()
                        .id(r.getId())
                        .reason(r.getReason())
                        .build())
                .toList();
    }
}
