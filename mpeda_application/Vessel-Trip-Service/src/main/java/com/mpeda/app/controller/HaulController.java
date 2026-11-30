package com.mpeda.app.controller;


import com.mpeda.app.dto.GpsPointRequest;
import com.mpeda.app.dto.GpsPointResponse;
import com.mpeda.app.service.HaulService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hauls")
public class HaulController {

    private final HaulService haulService;

    public HaulController(HaulService haulService) {
        this.haulService = haulService;
    }

    // 8. Capture GPS point
    // POST - http://localhost:8083/api/v1/hauls/{haulId}/gps
    @PostMapping("/{haulId}/gps")
    public ResponseEntity<GpsPointResponse> captureGpsPoint(@PathVariable UUID haulId,
                                                            @Valid @RequestBody GpsPointRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(haulService.captureGpsPoint(haulId, request));
    }
}