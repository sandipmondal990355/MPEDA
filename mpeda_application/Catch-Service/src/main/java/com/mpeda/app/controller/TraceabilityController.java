package com.mpeda.app.controller;

import com.mpeda.app.dto.TraceabilityResponse;
import com.mpeda.app.sevice.LotService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/traceability")
@RequiredArgsConstructor
public class TraceabilityController {

    private final LotService lotService;

    // 11. Traceability chain
    @GetMapping("/{lotId}")
    public ResponseEntity<TraceabilityResponse> getTraceability(@PathVariable("lotId") UUID lotId) {
        return ResponseEntity.ok(lotService.getTraceability(lotId));
    }
}