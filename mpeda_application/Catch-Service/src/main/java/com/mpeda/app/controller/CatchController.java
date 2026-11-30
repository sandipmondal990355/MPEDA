package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.sevice.CatchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catches")
@RequiredArgsConstructor
@Validated
public class CatchController {

    private final CatchService catchService;

    // 1. Add catch (with lat/long)
    @PostMapping
    public ResponseEntity<List<CatchResponse>> createCatch(@Valid @RequestBody CreateCatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catchService.createCatch(request));
    }

    // 2. PUT: update one or many species (DRAFT only)
    @PutMapping
    public ResponseEntity<List<CatchResponse>> updateCatches(
            @RequestBody @Size(min = 1, max = 50) List<@Valid UpdateCatchRequest> requests) {
        return ResponseEntity.ok(catchService.updateCatches(requests));
    }

    // 3. Submit one or many species (DRAFT -> SUBMITTED)
    @PostMapping("/submit")
    public ResponseEntity<List<CatchResponse>> submitCatches(
            @RequestBody @Size(min = 1, max = 50) List<UUID> catchIds) {
        return ResponseEntity.ok(catchService.submitCatches(catchIds));
    }

    // Read: get one catch
    @GetMapping("/{catchId}")
    public ResponseEntity<CatchResponse> getCatch(@PathVariable("catchId") UUID catchId) {
        return ResponseEntity.ok(catchService.getCatch(catchId));
    }

    // Read: search catches
    @GetMapping
    public ResponseEntity<PageResponse<CatchResponse>> searchCatches(
            @RequestParam(value = "tripId", required = false) UUID tripId,
            @RequestParam(value = "haulId", required = false) UUID haulId,
            @RequestParam(value = "status", required = false) CatchStatus status,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(catchService.searchCatches(tripId, haulId, status, pageable));
    }

    // Read: get all species catch details by tripId
    @GetMapping("/trip/{tripId}")
    public ResponseEntity<TripCatchesResponse> getCatchesByTrip(
            @PathVariable("tripId") UUID tripId,
            @RequestParam(value = "haulId", required = false) UUID haulId,
            @RequestParam(value = "status", required = false) CatchStatus status) {
        return ResponseEntity.ok(catchService.getCatchesByTrip(tripId, haulId, status));
    }


    @PostMapping("/offline-sync")
    public ResponseEntity<SyncResponse> synchronize(@Valid @RequestBody OfflineSyncRequest request) {
        return ResponseEntity.ok(catchService.synchronize(request));
    }

}