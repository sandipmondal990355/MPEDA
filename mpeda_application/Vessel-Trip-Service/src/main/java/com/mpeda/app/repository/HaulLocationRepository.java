package com.mpeda.app.repository;

import com.mpeda.app.entity.HaulLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HaulLocationRepository extends JpaRepository<HaulLocation, UUID> {

    Optional<HaulLocation> findFirstByHaulIdAndCapturedAtAndLatitudeAndLongitude(
            UUID haulId, OffsetDateTime capturedAt, BigDecimal latitude, BigDecimal longitude);

    @Query("""
           select l from HaulLocation l
           where l.haul.trip.id = :tripId
             and l.capturedAt between :from and :to
           order by l.capturedAt asc
           """)
    List<HaulLocation> findTrail(@Param("tripId") UUID tripId,
                                 @Param("from") OffsetDateTime from,
                                 @Param("to") OffsetDateTime to);
}