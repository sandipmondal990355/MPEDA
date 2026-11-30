package com.mpeda.app.repository;

import com.mpeda.app.entity.ShipmentVehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ShipmentVehicleRepository extends JpaRepository<ShipmentVehicle, UUID> {

    Optional<ShipmentVehicle> findFirstByShipmentIdOrderByAssignedAtDesc(UUID shipmentId);

    boolean existsByShipmentId(UUID shipmentId);
}
