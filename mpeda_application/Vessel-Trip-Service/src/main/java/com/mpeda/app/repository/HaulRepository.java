package com.mpeda.app.repository;

import com.mpeda.app.entity.Haul;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface HaulRepository extends JpaRepository<Haul, UUID> {
    Page<Haul> findByTripId(UUID tripId, Pageable pageable);
    Optional<Haul> findByTripIdAndHaulNo(UUID tripId, String haulNo);
}