package com.mpeda.app.repository;

import com.mpeda.app.entity.PlantReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlantReceiptRepository extends JpaRepository<PlantReceipt, UUID> {

    Optional<PlantReceipt> findByShipmentId(UUID shipmentId);

    boolean existsByShipmentId(UUID shipmentId);
}
