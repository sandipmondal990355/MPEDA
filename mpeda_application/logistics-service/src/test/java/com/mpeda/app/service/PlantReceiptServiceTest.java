package com.mpeda.app.service;

import com.mpeda.app.dto.PlantReceiptItemRequest;
import com.mpeda.app.dto.PlantReceiptRequest;
import com.mpeda.app.dto.PlantReceiptResponse;
import com.mpeda.app.entity.PlantReceipt;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlantReceiptServiceTest {

    ShipmentRepository shipments = mock(ShipmentRepository.class);
    ShipmentItemRepository shipmentItems = mock(ShipmentItemRepository.class);
    PlantReceiptRepository receipts = mock(PlantReceiptRepository.class);
    PlantReceiptItemRepository receiptItems = mock(PlantReceiptItemRepository.class);
    LogisticsEventService events = mock(LogisticsEventService.class);
    PlantReceiptService service;

    UUID id = UUID.randomUUID();
    OffsetDateTime arrived = OffsetDateTime.now().minusHours(1);

    @BeforeEach
    void setUp() {
        service = new PlantReceiptService(shipments, shipmentItems, receipts, receiptItems, events);
        when(receipts.save(any(PlantReceipt.class))).thenAnswer(inv -> {
            PlantReceipt r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });
        when(receiptItems.findByReceiptId(any())).thenReturn(List.of());
    }

    private Shipment shipment(ShipmentStatus status) {
        Shipment s = new Shipment();
        s.setId(id);
        s.setStatus(status);
        s.setArrivedAt(arrived);
        when(shipments.findByIdForUpdate(id)).thenReturn(Optional.of(s));
        return s;
    }

    private PlantReceiptRequest req(String qty, List<PlantReceiptItemRequest> lines) {
        return new PlantReceiptRequest(OffsetDateTime.now(), new BigDecimal(qty), "kg", "ok", lines);
    }

    @Test
    void recordMarksShipmentReceivedAndLogsEvent() {
        Shipment s = shipment(ShipmentStatus.ARRIVED);

        PlantReceiptResponse res = service.record(id, req("99.5", null));

        assertEquals("RECEIVED", res.status());
        assertEquals("KG", res.unit());
        assertEquals(ShipmentStatus.RECEIVED, s.getStatus());
        verify(events).record(eq(id), eq("PLANT_RECEIVED"), any(), isNull(), isNull(), anyString());
    }

    @Test
    void recordUnknownShipmentIs404() {
        when(shipments.findByIdForUpdate(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.record(id, req("1", null)));
    }

    @Test
    void recordBeforeArrivalIs409() {
        shipment(ShipmentStatus.DISPATCHED);
        assertThrows(ConflictException.class, () -> service.record(id, req("1", null)));
    }

    @Test
    void recordTwiceIs409() {
        shipment(ShipmentStatus.ARRIVED);
        when(receipts.existsByShipmentId(id)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.record(id, req("1", null)));
    }

    @Test
    void receivedBeforeArrivedIs400() {
        shipment(ShipmentStatus.ARRIVED);
        var bad = new PlantReceiptRequest(arrived.minusMinutes(5), BigDecimal.ONE, null, null, null);
        assertThrows(BadRequestException.class, () -> service.record(id, bad));
    }

    @Test
    void lineItemsMustBelongToShipmentAndSumToTotal() {
        shipment(ShipmentStatus.ARRIVED);
        UUID lot = UUID.randomUUID();
        ShipmentItem si = new ShipmentItem();
        si.setLotId(lot);
        when(shipmentItems.findByShipmentId(id)).thenReturn(List.of(si));

        // unknown lot
        assertThrows(BadRequestException.class, () -> service.record(id,
                req("5", List.of(new PlantReceiptItemRequest(UUID.randomUUID(), new BigDecimal("5"))))));
        // wrong total
        assertThrows(BadRequestException.class, () -> service.record(id,
                req("6", List.of(new PlantReceiptItemRequest(lot, new BigDecimal("5"))))));
        // ok
        assertDoesNotThrow(() -> service.record(id,
                req("5.000", List.of(new PlantReceiptItemRequest(lot, new BigDecimal("5"))))));
    }

    @Test
    void getWithoutReceiptIs404() {
        when(shipments.existsById(id)).thenReturn(true);
        when(receipts.findByShipmentId(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.get(id));
    }
}
