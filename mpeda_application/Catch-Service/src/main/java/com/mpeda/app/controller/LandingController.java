package com.mpeda.app.controller;

import com.mpeda.app.dto.CatchQuantityRequest;
import com.mpeda.app.dto.PageResponse;
import com.mpeda.app.dto.landing.CreateLandingRequest;
import com.mpeda.app.dto.landing.LandingItemResponse;
import com.mpeda.app.dto.landing.LandingResponse;
import com.mpeda.app.dto.landing.UpdateLandingRequest;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.sevice.LandingService;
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
@RequestMapping("/api/v1/landings")
@RequiredArgsConstructor
@Validated
public class LandingController {

    private final LandingService landingService;

    // 6. Create landing
    @PostMapping
    public ResponseEntity<LandingResponse> createLanding(@Valid @RequestBody CreateLandingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landingService.createLanding(request));
    }

    // Search landings
    @GetMapping
    public ResponseEntity<PageResponse<LandingResponse>> searchLandings(
            @RequestParam(value = "tripId", required = false) UUID tripId,
            @RequestParam(value = "landingCentreId", required = false) UUID landingCentreId,
            @RequestParam(value = "status", required = false) LandingStatus status,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "landedAt"));
        return ResponseEntity.ok(landingService.searchLandings(tripId, landingCentreId, status, pageable));
    }

    // 8. Get landing
    @GetMapping("/{landingId}")
    public ResponseEntity<LandingResponse> getLanding(@PathVariable("landingId") UUID landingId) {
        return ResponseEntity.ok(landingService.getLanding(landingId));
    }

    // Update landing / change status
    @PutMapping("/{landingId}")
    public ResponseEntity<LandingResponse> updateLanding(@PathVariable("landingId") UUID landingId,
                                                         @Valid @RequestBody UpdateLandingRequest request) {
        return ResponseEntity.ok(landingService.updateLanding(landingId, request));
    }

    // Delete landing
    @DeleteMapping("/{landingId}")
    public ResponseEntity<Void> deleteLanding(@PathVariable("landingId") UUID landingId) {
        landingService.deleteLanding(landingId);
        return ResponseEntity.noContent().build();
    }

    // 7. Add landing item
    @PostMapping("/{landingId}/items")
    public ResponseEntity<LandingItemResponse> addItem(@PathVariable("landingId") UUID landingId,
                                                       @Valid @RequestBody CatchQuantityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(landingService.addItem(landingId, request));
    }

    // Remove landing item
    @DeleteMapping("/{landingId}/items/{itemId}")
    public ResponseEntity<Void> deleteItem(@PathVariable("landingId") UUID landingId,
                                           @PathVariable("itemId") UUID itemId) {
        landingService.deleteItem(landingId, itemId);
        return ResponseEntity.noContent().build();
    }
}