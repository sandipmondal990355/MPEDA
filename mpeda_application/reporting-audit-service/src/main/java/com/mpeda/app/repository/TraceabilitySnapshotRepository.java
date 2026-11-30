package com.mpeda.app.repository;

import com.mpeda.app.entity.TraceabilitySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TraceabilitySnapshotRepository extends JpaRepository<TraceabilitySnapshot, UUID> {

    Optional<TraceabilitySnapshot> findFirstByLotIdOrderBySnapshotAtDesc(UUID lotId);
}
