package com.mpeda.app.service.impl;

import com.mpeda.app.dto.*;
import com.mpeda.app.entity.Trip;
import com.mpeda.app.entity.TripEvent;
import com.mpeda.app.enums.TripStatus;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.TripEventMapper;
import com.mpeda.app.repository.TripEventRepository;
import com.mpeda.app.repository.TripRepository;
import com.mpeda.app.service.TripEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TripEventServiceImpl implements TripEventService {

    private final TripRepository tripRepository;
    private final TripEventRepository eventRepository;
    private final TripEventMapper eventMapper;

    public TripEventServiceImpl(TripRepository tripRepository, TripEventRepository eventRepository, TripEventMapper eventMapper) {
        this.tripRepository = tripRepository;
        this.eventRepository = eventRepository;
        this.eventMapper = eventMapper;
    }

    @Override
    @Transactional
    public SyncResponse synchronize(OfflineSyncRequest request) {
        List<SyncEventResult> results = new ArrayList<>();
        int applied = 0;
        int duplicates = 0;
        int rejected = 0;

        for (OfflineEventRequest item : request.getEvents()) {

            var existing = eventRepository.findByClientTransactionId(item.getClientTransactionId());
            if (existing.isPresent()) {
                if (!existing.get().getTrip().getId().equals(item.getTripId())) {
                    // same idempotency key reused for another trip = client bug, abort whole batch
                    throw new ConflictException("clientTransactionId '" + item.getClientTransactionId()
                            + "' already used for a different trip");
                }
                duplicates++;
                results.add(SyncEventResult.builder()
                        .clientTransactionId(item.getClientTransactionId())
                        .status(SyncStatus.DUPLICATE)
                        .eventId(existing.get().getId())
                        .message("Already synchronized")
                        .build());
                continue;
            }

            Trip trip = tripRepository.findById(item.getTripId()).orElse(null);
            if (trip == null) {
                rejected++;
                results.add(rejected(item, "Trip not found: " + item.getTripId()));
                continue;
            }
            if (trip.getStatus() == TripStatus.CLOSED || trip.getStatus() == TripStatus.CANCELLED) {
                rejected++;
                results.add(rejected(item, "Trip is " + trip.getStatus()));
                continue;
            }

            TripEvent event = eventMapper.toEntity(
                    item, trip, request.getDeviceId(), request.getClientTransactionId());
            event = eventRepository.save(event);

            applied++;
            results.add(SyncEventResult.builder()
                    .clientTransactionId(item.getClientTransactionId())
                    .status(SyncStatus.APPLIED)
                    .eventId(event.getId())
                    .build());
        }

        return SyncResponse.builder()
                .clientTransactionId(request.getClientTransactionId())
                .deviceId(request.getDeviceId())
                .received(request.getEvents().size())
                .applied(applied)
                .duplicates(duplicates)
                .rejected(rejected)
                .results(results)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TripEventResponse> getTripEvents(UUID tripId, Pageable pageable) {
        if (!tripRepository.existsById(tripId)) {
            throw ResourceNotFoundException.of("Trip", tripId);
        }
        return PageResponse.from(
                eventRepository.findByTripId(tripId, PageUtils.cap(pageable)),
                eventMapper::toResponse);
    }

    private SyncEventResult rejected(OfflineEventRequest item, String message) {
        return SyncEventResult.builder()
                .clientTransactionId(item.getClientTransactionId())
                .status(SyncStatus.REJECTED)
                .message(message)
                .build();
    }
}