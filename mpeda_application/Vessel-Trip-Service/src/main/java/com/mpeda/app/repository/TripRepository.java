package com.mpeda.app.repository;

import com.mpeda.app.entity.Trip;
import com.mpeda.app.enums.TripStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripRepository extends JpaRepository<Trip, UUID> {

//    Optional<Trip> findFirstByVesselIdAndMasterUserIdAndDepartureAt(UUID vesselId, UUID masterUserId, OffsetDateTime departureAt);
//
//    Optional<Trip> findFirstByVesselIdAndMasterUserIdAndDepartureAtAndStatus(
//            UUID vesselId, UUID masterUserId, OffsetDateTime departureAt, TripStatus status);
//
//    boolean existsByVesselIdAndStatus(UUID vesselId, TripStatus status);
//
//    boolean existsByVesselIdAndStatusAndIdNot(UUID vesselId, TripStatus status, UUID id);
//
//    @Query("""
//           select t from Trip t
//           where (:vesselId is null or t.vesselId = :vesselId)
//             and (:status is null or t.status = :status)
//             and t.departureAt >= :dateFrom
//             and t.departureAt <= :dateTo
//           """)
//    Page<Trip> search(@Param("vesselId") UUID vesselId,
//                      @Param("status") TripStatus status,
//                      @Param("dateFrom") OffsetDateTime dateFrom,
//                      @Param("dateTo") OffsetDateTime dateTo,
//                      Pageable pageable);


    Optional<Trip> findFirstByVesselIdAndMasterUserIdAndDepartureAt(UUID vesselId, UUID masterUserId, OffsetDateTime departureAt);

    Optional<Trip> findFirstByVesselIdAndMasterUserIdAndDepartureAtAndStatus(
            UUID vesselId, UUID masterUserId, OffsetDateTime departureAt, TripStatus status);

    boolean existsByVesselIdAndStatus(UUID vesselId, TripStatus status);

    boolean existsByVesselIdAndStatusAndIdNot(UUID vesselId, TripStatus status, UUID id);

    /** Count of trips with the given status whose arrivalAt falls in [from, to). */
    @Query("""
           select count(t) from Trip t
           where t.status = :status
             and t.arrivalAt >= :from
             and t.arrivalAt < :to
           """)
    long countByStatusAndArrivalAtBetween(@Param("status") TripStatus status,
                                          @Param("from") OffsetDateTime from,
                                          @Param("to") OffsetDateTime to);

    /** Trips that arrived in [from, to) from the given departure (home) port. */
    @Query("""
           select t from Trip t
           where t.departurePortId = :portId
             and t.arrivalAt >= :from
             and t.arrivalAt < :to
             and t.status in :statuses
           """)
    Page<Trip> findLandings(@Param("portId") UUID portId,
                            @Param("from") OffsetDateTime from,
                            @Param("to") OffsetDateTime to,
                            @Param("statuses") Collection<TripStatus> statuses,
                            Pageable pageable);

    @Query("""
           select t from Trip t
           where (:vesselId is null or t.vesselId = :vesselId)
             and (:status is null or t.status = :status)
             and t.departureAt >= :dateFrom
             and t.departureAt <= :dateTo
           """)
    Page<Trip> search(@Param("vesselId") UUID vesselId,
                      @Param("status") TripStatus status,
                      @Param("dateFrom") OffsetDateTime dateFrom,
                      @Param("dateTo") OffsetDateTime dateTo,
                      Pageable pageable);
}