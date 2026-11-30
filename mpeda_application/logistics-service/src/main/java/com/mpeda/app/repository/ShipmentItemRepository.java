package com.mpeda.app.repository;

import com.mpeda.app.entity.ShipmentItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ShipmentItemRepository extends JpaRepository<ShipmentItem, UUID> {

    List<ShipmentItem> findByShipmentId(UUID shipmentId);

    boolean existsByShipmentId(UUID shipmentId);

    boolean existsByShipmentIdAndLotId(UUID shipmentId, UUID lotId);
}
