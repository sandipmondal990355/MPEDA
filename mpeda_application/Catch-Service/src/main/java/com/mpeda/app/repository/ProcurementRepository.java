package com.mpeda.app.repository;

import com.mpeda.app.entity.Procurement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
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
              and (
                   :status is null
                   or (:status = 'RESERVED' and (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\'))
                   or (:status = 'PENDING_APPROVAL' and (p.status = 'PENDING_APPROVAL' or p.status like '%\\_PENDING\\_APPROVAL' escape '\\'))
                   or (:status = 'CONFIRMED' and (p.status = 'CONFIRMED' or p.status like '%\\_CONFIRMED' escape '\\'))
                   or (:status <> 'RESERVED' and :status <> 'PENDING_APPROVAL' and :status <> 'CONFIRMED' and p.status = :status)
              )
              and (:buyerId is null or p.buyerId = :buyerId)
            order by p.createdAt asc
            """)
    List<Procurement> findByVesselIdAndTripId(@Param("vesselId") UUID vesselId,
                                              @Param("tripId") UUID tripId,
                                              @Param("status") String status,
                                              @Param("buyerId") UUID buyerId);

    @Query("""
            select p from Procurement p
            where (
                   (:status is null and (p.status = 'PENDING_APPROVAL' or p.status like '%\\_PENDING\\_APPROVAL' escape '\\'))
                   or (:status = 'PENDING_APPROVAL' and (p.status = 'PENDING_APPROVAL' or p.status like '%\\_PENDING\\_APPROVAL' escape '\\'))
                   or (:status is not null and :status <> 'PENDING_APPROVAL' and p.status = :status)
              )
              and (:sellerId is null or p.sellerId = :sellerId)
              and (:captainId is null or p.captainId = :captainId)
              and (:buyerId is null or p.buyerId = :buyerId)
              and (:vesselId is null or p.vesselId = :vesselId)
              and (:tripId is null or p.tripId = :tripId)
            order by p.updatedAt desc, p.createdAt desc
            """)
    List<Procurement> findAllPendingApproval(@Param("status") String status,
                                             @Param("sellerId") UUID sellerId,
                                             @Param("captainId") UUID captainId,
                                             @Param("buyerId") UUID buyerId,
                                             @Param("vesselId") UUID vesselId,
                                             @Param("tripId") UUID tripId);

    @Query("""
            select p from Procurement p
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and p.buyerId = :buyerId
              and p.lotId is not null
              and trim(p.lotId) <> ''
            order by p.createdAt asc
            """)
    List<Procurement> findLotsByVesselIdAndTripIdAndBuyerId(@Param("vesselId") UUID vesselId,
                                                            @Param("tripId") UUID tripId,
                                                            @Param("buyerId") UUID buyerId);

    @Query("""
            select p from Procurement p
            where p.buyerId = :agentId
              and p.lotId is not null
              and trim(p.lotId) <> ''
              and p.status <> 'CANCELLED'
            order by p.createdAt desc
            """)
    List<Procurement> findAllLotsByAgent(@Param("agentId") UUID agentId);

    @Query("""
            select p from Procurement p
            where p.buyerId = :agentId
              and p.lotId is not null
              and trim(p.lotId) <> ''
              and p.status <> 'CANCELLED'
              and p.createdAt >= :startOfDay
              and p.createdAt < :endOfDay
            order by p.createdAt desc
            """)
    List<Procurement> findTodayLotsByAgent(@Param("agentId") UUID agentId,
                                           @Param("startOfDay") OffsetDateTime startOfDay,
                                           @Param("endOfDay") OffsetDateTime endOfDay);

    @Query("""
            select p from Procurement p
            where p.buyerId in :agentIds
              and p.lotId is not null
              and trim(p.lotId) <> ''
              and p.status <> 'CANCELLED'
            order by p.createdAt desc
            """)
    List<Procurement> findAllLotsByAgents(@Param("agentIds") Collection<UUID> agentIds);

    @Query("""
            select p from Procurement p
            where p.buyerId in :agentIds
              and p.lotId is not null
              and trim(p.lotId) <> ''
              and p.status <> 'CANCELLED'
              and p.createdAt >= :startOfDay
              and p.createdAt < :endOfDay
            order by p.createdAt desc
            """)
    List<Procurement> findTodayLotsByAgents(@Param("agentIds") Collection<UUID> agentIds,
                                            @Param("startOfDay") OffsetDateTime startOfDay,
                                            @Param("endOfDay") OffsetDateTime endOfDay);

    @Query("""
            select p from Procurement p
            where p.tripId = :tripId
              and p.catchId in :catchIds
              and (
                   p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\'
                   or p.status = 'CONFIRMED' or p.status like '%\\_CONFIRMED' escape '\\'
              )
            order by p.updatedAt desc, p.createdAt desc
            """)
    List<Procurement> findActiveByTripIdAndCatchIds(@Param("tripId") UUID tripId,
                                                    @Param("catchIds") Collection<UUID> catchIds);

    List<Procurement> findByLotIdIn(Collection<String> lotIds);

    @Query("""
            select p from Procurement p
            where p.lotId is not null
              and upper(trim(p.lotId)) = upper(trim(:lotId))
            order by p.createdAt asc
            """)
    List<Procurement> findByLotId(@Param("lotId") String lotId);

    @Query("""
            select p from Procurement p
            where p.catchId = :catchId
              and (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\')
            """)
    List<Procurement> findReservedByCatchId(@Param("catchId") UUID catchId);

    @Query("""
            select coalesce(sum(p.actualWeight), 0) from Procurement p
            where p.catchId = :catchId
              and (p.status = 'CONFIRMED' or p.status like '%\\_CONFIRMED' escape '\\')
            """)
    BigDecimal sumConfirmedWeightByCatchId(@Param("catchId") UUID catchId);

    @Query("""
            select p from Procurement p
            where p.catchId = :catchId
              and (p.status = 'CONFIRMED' or p.status like '%\\_CONFIRMED' escape '\\')
            order by p.confirmedAt desc, p.createdAt desc
            """)
    List<Procurement> findConfirmedByCatchIdOrderByConfirmedAtDesc(@Param("catchId") UUID catchId);

    @Query("""
            select p from Procurement p
            where p.catchId = :catchId
              and (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\')
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    List<Procurement> findExpiredReservationsForCatch(@Param("catchId") UUID catchId, @Param("now") OffsetDateTime now);

    @Query("""
            select p from Procurement p
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\')
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    List<Procurement> findExpiredReservationsForVesselAndTrip(@Param("vesselId") UUID vesselId,
                                                              @Param("tripId") UUID tripId,
                                                              @Param("now") OffsetDateTime now);

    @Query("""
            select p from Procurement p
            where (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\')
              and p.lockedUntil is not null
              and p.lockedUntil <= :now
            """)
    List<Procurement> findAllExpiredReservations(@Param("now") OffsetDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Procurement p
            set p.status = case
                    when p.status like '%\\_RESERVED' escape '\\'
                        then concat(substring(p.status, 1, length(p.status) - 9), '_CONFIRMED')
                    else 'CONFIRMED'
                end,
                p.lockedAt = null,
                p.lockedUntil = null,
                p.confirmedAt = :now,
                p.updatedAt = :now
            where p.vesselId = :vesselId
              and p.tripId = :tripId
              and p.speciesId = :speciesId
              and (p.status = 'RESERVED' or p.status like '%\\_RESERVED' escape '\\')
            """)
    int confirmReservedByVesselTripAndSpecies(@Param("vesselId") UUID vesselId,
                                              @Param("tripId") UUID tripId,
                                              @Param("speciesId") UUID speciesId,
                                              @Param("now") OffsetDateTime now);
}
