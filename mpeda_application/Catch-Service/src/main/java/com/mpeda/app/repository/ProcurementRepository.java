package com.mpeda.app.repository;

import com.mpeda.app.entity.Procurement;
import com.mpeda.app.enums.ProcurementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcurementRepository extends JpaRepository<Procurement, UUID> {

    Optional<Procurement> findByIdAndTripIdAndVesselId(UUID id, UUID tripId, UUID vesselId);

    @Query("""
            select p from Procurement p
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and (:status is null or p.status = :status)
              and (:buyerId is null or p.buyerId = :buyerId)
            order by p.createdAt asc
            """)
    List<Procurement> findByVesselIdAndTripId(@Param("vesselId") UUID vesselId,
                                              @Param("tripId") UUID tripId,
                                              @Param("status") ProcurementStatus status,
                                              @Param("buyerId") UUID buyerId);

    List<Procurement> findByCatchIdAndStatus(UUID catchId, ProcurementStatus status);

    @Query("""
            select coalesce(sum(p.actualWeight), 0) from Procurement p
            where p.catchId = :catchId
              and p.status = com.mpeda.app.enums.ProcurementStatus.CONFIRMED
            """)
    BigDecimal sumConfirmedWeightByCatchId(@Param("catchId") UUID catchId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Procurement p
            set p.status = com.mpeda.app.enums.ProcurementStatus.CANCELLED,
                p.lockedUntil = null,
                p.updatedAt = :now
            where p.catchId = :catchId
              and p.status = com.mpeda.app.enums.ProcurementStatus.RESERVED
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    int expireReservationsForCatch(@Param("catchId") UUID catchId, @Param("now") OffsetDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Procurement p
            set p.status = com.mpeda.app.enums.ProcurementStatus.CANCELLED,
                p.lockedUntil = null,
                p.updatedAt = :now
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and p.status = com.mpeda.app.enums.ProcurementStatus.RESERVED
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    int expireReservationsForVesselAndTrip(@Param("vesselId") UUID vesselId,
                                           @Param("tripId") UUID tripId,
                                           @Param("now") OffsetDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Procurement p
            set p.status = com.mpeda.app.enums.ProcurementStatus.CANCELLED,
                p.lockedUntil = null,
                p.updatedAt = :now
            where p.status = com.mpeda.app.enums.ProcurementStatus.RESERVED
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    int expireAllStaleReservations(@Param("now") OffsetDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Procurement p
            set p.status = com.mpeda.app.enums.ProcurementStatus.CONFIRMED,
                p.lockedAt = null,
                p.lockedUntil = null,
                p.confirmedAt = :now,
                p.updatedAt = :now
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and p.speciesId = :speciesId
              and p.status = com.mpeda.app.enums.ProcurementStatus.RESERVED
            """)
    int confirmReservedByVesselTripAndSpecies(@Param("vesselId") UUID vesselId,
                                              @Param("tripId") UUID tripId,
                                              @Param("speciesId") UUID speciesId,
                                              @Param("now") OffsetDateTime now);
}
