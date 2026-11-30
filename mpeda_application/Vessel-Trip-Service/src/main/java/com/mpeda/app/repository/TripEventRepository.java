package com.mpeda.app.repository;

import com.mpeda.app.entity.TripEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TripEventRepository extends JpaRepository<TripEvent, UUID> {
    Page<TripEvent> findByTripId(UUID tripId, Pageable pageable);
    Optional<TripEvent> findByClientTransactionId(String clientTransactionId);
    Optional<TripEvent> findFirstByTrip_IdAndEventTypeOrderByEventAtDesc(UUID tripId, String eventType);

    List<TripEvent> findByTrip_IdInAndEventTypeIn(Collection<UUID> tripIds, Collection<String> eventTypes);
}