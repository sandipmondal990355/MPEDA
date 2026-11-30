package com.mpeda.app.repository;

import com.mpeda.app.entity.Shipment;
import com.mpeda.app.entity.ShipmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID>, JpaSpecificationExecutor<Shipment> {

    /** Row lock so that concurrent state transitions on one shipment are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Shipment s where s.id = :id")
    Optional<Shipment> findByIdForUpdate(@Param("id") UUID id);

    boolean existsBySourceLocationIdAndDestinationPlantIdAndPlannedAtAndStatusIn(
            UUID sourceLocationId, UUID destinationPlantId, OffsetDateTime plannedAt, Collection<ShipmentStatus> statuses);

    @Query(value = "select nextval('shipment_no_seq')", nativeQuery = true)
    Long nextShipmentSequence();
}
