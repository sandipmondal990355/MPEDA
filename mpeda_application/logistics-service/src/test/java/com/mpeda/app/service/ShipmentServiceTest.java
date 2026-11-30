package com.mpeda.app.service;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.Shipment;
import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.NotFoundException;
import com.mpeda.app.repository.ShipmentItemRepository;
import com.mpeda.app.repository.ShipmentRepository;
import com.mpeda.app.repository.ShipmentVehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

class ShipmentServiceTest {

    ShipmentRepository shipments = mock(ShipmentRepository.class);
    ShipmentVehicleRepository vehicles = mock(ShipmentVehicleRepository.class);
    ShipmentItemRepository items = mock(ShipmentItemRepository.class);
    LogisticsEventService events = mock(LogisticsEventService.class);
    ShipmentService service;

    UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ShipmentService(shipments, vehicles, items, events);
        when(shipments.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Shipment shipment(ShipmentStatus status) {
        Shipment s = new Shipment();
        s.setId(id);
        s.setShipmentNo("SHP-TEST-000001");
        s.setSourceLocationId(UUID.randomUUID());
        s.setDestinationPlantId(UUID.randomUUID());
        s.setStatus(status);
        s.setCreatedAt(OffsetDateTime.now());
        return s;
    }

    private void found(Shipment s) {
        when(shipments.findByIdForUpdate(id)).thenReturn(Optional.of(s));
    }

    @Test
    void createGeneratesShipmentNoAndLogsEvent() {
        when(shipments.nextShipmentSequence()).thenReturn(42L);
        var req = new CreateShipmentRequest(UUID.randomUUID(), UUID.randomUUID(), OffsetDateTime.now().plusDays(1));

        ShipmentResponse res = service.create(req);

        assertTrue(res.shipmentNo().matches("SHP-\\d{8}-000042"));
        assertEquals("CREATED", res.status());
        verify(events).record(any(), eq("SHIPMENT_CREATED"), any(), isNull(), isNull(), anyString());
    }

    @Test
    void createRejectsDuplicateActiveShipment() {
        when(shipments.existsBySourceLocationIdAndDestinationPlantIdAndPlannedAtAndStatusIn(any(), any(), any(), anyCollection()))
                .thenReturn(true);
        var req = new CreateShipmentRequest(UUID.randomUUID(), UUID.randomUUID(), OffsetDateTime.now());
        assertThrows(ConflictException.class, () -> service.create(req));
        verify(shipments, never()).save(any());
    }

    @Test
    void getUnknownShipmentIs404() {
        when(shipments.findById(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.get(id));
    }

    @Test
    void assignVehicleUnknownShipmentIs404() {
        when(shipments.findByIdForUpdate(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.assignVehicle(id, new AssignVehicleRequest(UUID.randomUUID(), "A", null)));
    }

    @Test
    void assignVehicleAfterDispatchIs400() {
        found(shipment(ShipmentStatus.DISPATCHED));
        assertThrows(BadRequestException.class,
                () -> service.assignVehicle(id, new AssignVehicleRequest(UUID.randomUUID(), "A", null)));
    }

    @Test
    void addItemDuplicateLotIs409() {
        found(shipment(ShipmentStatus.CREATED));
        UUID lot = UUID.randomUUID();
        when(items.existsByShipmentIdAndLotId(id, lot)).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.addItem(id, new AddShipmentItemRequest(lot, BigDecimal.TEN, "kg")));
    }

    @Test
    void addItemNormalizesUnitAndDefaultsToKg() {
        found(shipment(ShipmentStatus.CREATED));
        when(items.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var a = service.addItem(id, new AddShipmentItemRequest(UUID.randomUUID(), BigDecimal.ONE, " ton "));
        var b = service.addItem(id, new AddShipmentItemRequest(UUID.randomUUID(), BigDecimal.ONE, null));

        assertEquals("TON", a.unit());
        assertEquals("KG", b.unit());
    }

    @Test
    void dispatchRequiresVehicleAndItems() {
        found(shipment(ShipmentStatus.CREATED));
        var req = new DispatchRequest(null, null, null);

        assertThrows(BadRequestException.class, () -> service.dispatch(id, req));   // no vehicle

        when(vehicles.existsByShipmentId(id)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> service.dispatch(id, req));   // no items
    }

    @Test
    void dispatchTwiceIs409() {
        found(shipment(ShipmentStatus.DISPATCHED));
        assertThrows(ConflictException.class, () -> service.dispatch(id, new DispatchRequest(null, null, null)));
    }

    @Test
    void dispatchRejectsHalfCoordinatePair() {
        found(shipment(ShipmentStatus.CREATED));
        assertThrows(BadRequestException.class,
                () -> service.dispatch(id, new DispatchRequest(null, new BigDecimal("12.5"), null)));
    }

    @Test
    void dispatchHappyPath() {
        Shipment s = shipment(ShipmentStatus.CREATED);
        found(s);
        when(vehicles.existsByShipmentId(id)).thenReturn(true);
        when(items.existsByShipmentId(id)).thenReturn(true);
        when(vehicles.findFirstByShipmentIdOrderByAssignedAtDesc(id)).thenReturn(Optional.empty());
        when(items.findByShipmentId(id)).thenReturn(java.util.List.of());

        ShipmentResponse res = service.dispatch(id,
                new DispatchRequest(null, new BigDecimal("12.9716"), new BigDecimal("77.5946")));

        assertEquals("DISPATCHED", res.status());
        assertNotNull(res.dispatchedAt());
        verify(events).record(eq(id), eq("DISPATCHED"), any(), eq(new BigDecimal("12.9716")), eq(new BigDecimal("77.5946")), anyString());
    }

    @Test
    void arriveRequiresDispatchedState() {
        found(shipment(ShipmentStatus.CREATED));
        assertThrows(ConflictException.class, () -> service.arrive(id, new ArriveRequest(null, null, null)));
    }

    @Test
    void arriveBeforeDispatchIs400() {
        Shipment s = shipment(ShipmentStatus.DISPATCHED);
        s.setDispatchedAt(OffsetDateTime.now());
        found(s);
        assertThrows(BadRequestException.class,
                () -> service.arrive(id, new ArriveRequest(s.getDispatchedAt().minusHours(1), null, null)));
    }

    @Test
    void arriveHappyPath() {
        Shipment s = shipment(ShipmentStatus.DISPATCHED);
        s.setDispatchedAt(OffsetDateTime.now().minusHours(3));
        found(s);
        when(vehicles.findFirstByShipmentIdOrderByAssignedAtDesc(id)).thenReturn(Optional.empty());
        when(items.findByShipmentId(id)).thenReturn(java.util.List.of());

        ShipmentResponse res = service.arrive(id, new ArriveRequest(null, null, null));

        assertEquals("ARRIVED", res.status());
        assertNotNull(res.arrivedAt());
    }

    @Test
    void searchRejectsInvertedDateRange() {
        assertThrows(BadRequestException.class, () -> service.search(null, null,
                java.time.LocalDate.of(2026, 2, 1), java.time.LocalDate.of(2026, 1, 1), 0, 20));
    }
}
