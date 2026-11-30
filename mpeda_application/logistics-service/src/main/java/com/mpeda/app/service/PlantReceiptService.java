package com.mpeda.app.service;

import com.mpeda.app.dto.PlantReceiptItemRequest;
import com.mpeda.app.dto.PlantReceiptItemResponse;
import com.mpeda.app.dto.PlantReceiptRequest;
import com.mpeda.app.dto.PlantReceiptResponse;
import com.mpeda.app.entity.PlantReceipt;
import com.mpeda.app.entity.PlantReceiptItem;
import com.mpeda.app.entity.Shipment;
import com.mpeda.app.entity.ShipmentItem;
import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.PlantReceiptItemRepository;
import com.mpeda.app.repository.PlantReceiptRepository;
import com.mpeda.app.repository.ShipmentItemRepository;
import com.mpeda.app.repository.ShipmentRepository;
import com.mpeda.app.util.JsonPayload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PlantReceiptService {

    private final ShipmentRepository shipments;
    private final ShipmentItemRepository shipmentItems;
    private final PlantReceiptRepository receipts;
    private final PlantReceiptItemRepository receiptItems;
    private final LogisticsEventService events;

    public PlantReceiptService(ShipmentRepository shipments, ShipmentItemRepository shipmentItems,
                               PlantReceiptRepository receipts, PlantReceiptItemRepository receiptItems,
                               LogisticsEventService events) {
        this.shipments = shipments;
        this.shipmentItems = shipmentItems;
        this.receipts = receipts;
        this.receiptItems = receiptItems;
        this.events = events;
    }

    // 8. POST /shipments/{id}/plant-receipt -----------------------------------------------------------------

    @Transactional
    public PlantReceiptResponse record(UUID shipmentId, PlantReceiptRequest req) {
        Shipment s = shipments.findByIdForUpdate(shipmentId)
                .orElseThrow(() -> new NotFoundException("Shipment not found: " + shipmentId));
        if (receipts.existsByShipmentId(shipmentId)) {
            throw new ConflictException("A plant receipt is already recorded for this shipment");
        }
        if (s.getStatus() != ShipmentStatus.ARRIVED) {
            throw new ConflictException("Plant receipt can only be recorded for an ARRIVED shipment (current: " + s.getStatus() + ")");
        }
        if (s.getArrivedAt() != null && req.receivedAt().isBefore(s.getArrivedAt())) {
            throw new BadRequestException("receivedAt must not be before arrivedAt");
        }
        List<PlantReceiptItemRequest> lines = req.items() == null ? List.of() : req.items();
        validateLines(shipmentId, req.receivedQuantity(), lines);

        PlantReceipt r = new PlantReceipt();
        r.setShipmentId(shipmentId);
        r.setReceivedAt(req.receivedAt());
        r.setReceivedQuantity(req.receivedQuantity());
        r.setUnit(ShipmentService.normalizeUnit(req.unit()));
        r.setRemarks(req.remarks() == null || req.remarks().isBlank() ? null : req.remarks().trim());
        r.setStatus("RECEIVED");
        r = receipts.save(r);

        for (PlantReceiptItemRequest line : lines) {
            PlantReceiptItem item = new PlantReceiptItem();
            item.setReceiptId(r.getId());
            item.setLotId(line.lotId());
            item.setReceivedQuantity(line.receivedQuantity());
            receiptItems.save(item);
        }

        s.setStatus(ShipmentStatus.RECEIVED);
        shipments.save(s);

        events.record(shipmentId, "PLANT_RECEIVED", req.receivedAt(), null, null, JsonPayload.of(
                "receiptId", r.getId(),
                "receivedQuantity", r.getReceivedQuantity(),
                "unit", r.getUnit()));
        return toResponse(r);
    }

    // 9. GET /shipments/{id}/receipt ------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PlantReceiptResponse get(UUID shipmentId) {
        if (!shipments.existsById(shipmentId)) {
            throw new NotFoundException("Shipment not found: " + shipmentId);
        }
        PlantReceipt r = receipts.findByShipmentId(shipmentId)
                .orElseThrow(() -> new NotFoundException("No plant receipt recorded for shipment " + shipmentId));
        return toResponse(r);
    }

    // helpers -----------------------------------------------------------------------------------------------

    private void validateLines(UUID shipmentId, BigDecimal total, List<PlantReceiptItemRequest> lines) {
        if (lines.isEmpty()) {
            return;
        }
        Set<UUID> shipped = shipmentItems.findByShipmentId(shipmentId).stream()
                .map(ShipmentItem::getLotId).collect(Collectors.toSet());
        Set<UUID> seen = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (PlantReceiptItemRequest line : lines) {
            if (!shipped.contains(line.lotId())) {
                throw new BadRequestException("Lot " + line.lotId() + " is not part of this shipment");
            }
            if (!seen.add(line.lotId())) {
                throw new BadRequestException("Lot " + line.lotId() + " appears more than once in items");
            }
            sum = sum.add(line.receivedQuantity());
        }
        if (sum.compareTo(total) != 0) {
            throw new BadRequestException("Sum of item quantities (" + sum.toPlainString()
                    + ") must equal receivedQuantity (" + total.toPlainString() + ")");
        }
    }

    private PlantReceiptResponse toResponse(PlantReceipt r) {
        List<PlantReceiptItemResponse> lines = receiptItems.findByReceiptId(r.getId()).stream()
                .map(i -> new PlantReceiptItemResponse(i.getId(), i.getLotId(), i.getReceivedQuantity()))
                .toList();
        return new PlantReceiptResponse(r.getId(), r.getShipmentId(), r.getReceivedAt(), r.getReceivedQuantity(),
                r.getUnit(), r.getRemarks(), r.getStatus(), lines);
    }
}
