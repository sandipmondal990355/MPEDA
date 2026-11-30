package com.mpeda.app.controller;

import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.lot.CreateLotRequest;
import com.mpeda.app.dto.lot.LotResponse;
import com.mpeda.app.dto.lot.UpdateLotRequest;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.sevice.LotService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lots")
@RequiredArgsConstructor
@Validated
public class LotController {

    private final LotService lotService;

    // 9. Create lot
    @PostMapping
    public ResponseEntity<LotResponse> createLot(@Valid @RequestBody CreateLotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lotService.createLot(request));
    }

    // Search lots
    @GetMapping
    public ResponseEntity<PageResponse<LotResponse>> searchLots(
            @RequestParam(value = "landingId", required = false) UUID landingId,
            @RequestParam(value = "status", required = false) LotStatus status,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(lotService.searchLots(landingId, status, pageable));
    }

    // 10. Get lot
    @GetMapping("/{lotId}")
    public ResponseEntity<LotResponse> getLot(@PathVariable("lotId") UUID lotId) {
        return ResponseEntity.ok(lotService.getLot(lotId));
    }

    // Update lot / change status
    @PutMapping("/{lotId}")
    public ResponseEntity<LotResponse> updateLot(@PathVariable("lotId") UUID lotId,
                                                 @Valid @RequestBody UpdateLotRequest request) {
        return ResponseEntity.ok(lotService.updateLot(lotId, request));
    }

    // Delete lot
    @DeleteMapping("/{lotId}")
    public ResponseEntity<Void> deleteLot(@PathVariable("lotId") UUID lotId) {
        lotService.deleteLot(lotId);
        return ResponseEntity.noContent().build();
    }
}