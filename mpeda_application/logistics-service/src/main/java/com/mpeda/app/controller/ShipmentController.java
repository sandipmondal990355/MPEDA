package com.mpeda.app.controller;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.service.LogisticsEventService;
import com.mpeda.app.service.PlantReceiptService;
import com.mpeda.app.service.ShipmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import com.mpeda.app.security.SecurityRoles;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipments")
@Tag(name = "Shipments")
public class ShipmentController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ShipmentService shipmentService;
    private final PlantReceiptService receiptService;
    private final LogisticsEventService eventService;

    public ShipmentController(ShipmentService shipmentService, PlantReceiptService receiptService,
                              LogisticsEventService eventService) {
        this.shipmentService = shipmentService;
        this.receiptService = receiptService;
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse create(@Valid @RequestBody CreateShipmentRequest request) {
        return shipmentService.create(request);
    }

    @GetMapping
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PageResponse<ShipmentResponse> search(
            @RequestParam(required = false) ShipmentStatus status,
            @RequestParam(required = false) UUID plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        checkPaging(page, size);
        return shipmentService.search(status, plantId, dateFrom, dateTo, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public ShipmentResponse get(@PathVariable UUID id) {
        return shipmentService.get(id);
    }

    @PostMapping("/{id}/vehicle")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentVehicleResponse assignVehicle(@PathVariable UUID id, @Valid @RequestBody AssignVehicleRequest request) {
        return shipmentService.assignVehicle(id, request);
    }

    @PostMapping("/{id}/items")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentItemResponse addItem(@PathVariable UUID id, @Valid @RequestBody AddShipmentItemRequest request) {
        return shipmentService.addItem(id, request);
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    public ShipmentResponse dispatch(@PathVariable UUID id, @Valid @RequestBody(required = false) DispatchRequest request) {
        return shipmentService.dispatch(id, request != null ? request : new DispatchRequest(null, null, null));
    }

    @PostMapping("/{id}/arrive")
    @PreAuthorize(SecurityRoles.HAS_VEHICLE_WRITE)
    public ShipmentResponse arrive(@PathVariable UUID id, @Valid @RequestBody(required = false) ArriveRequest request) {
        return shipmentService.arrive(id, request != null ? request : new ArriveRequest(null, null, null));
    }

    @PostMapping("/{id}/plant-receipt")
    @PreAuthorize(SecurityRoles.HAS_PLANT_WRITE)
    @ResponseStatus(HttpStatus.CREATED)
    public PlantReceiptResponse recordPlantReceipt(@PathVariable UUID id, @Valid @RequestBody PlantReceiptRequest request) {
        return receiptService.record(id, request);
    }

    @GetMapping("/{id}/receipt")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PlantReceiptResponse getPlantReceipt(@PathVariable UUID id) {
        return receiptService.get(id);
    }

    @GetMapping("/{id}/events")
    @PreAuthorize(SecurityRoles.HAS_ANY_STAKEHOLDER)
    public PageResponse<LogisticsEventResponse> events(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        checkPaging(page, size);
        return eventService.list(id, page, size);
    }

    private static void checkPaging(int page, int size) {
        if (page < 0) {
            throw new BadRequestException("page must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }
}
