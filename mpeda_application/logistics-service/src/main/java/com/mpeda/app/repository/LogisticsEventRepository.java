package com.mpeda.app.repository;

import com.mpeda.app.entity.LogisticsEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LogisticsEventRepository extends JpaRepository<LogisticsEvent, UUID> {

    Page<LogisticsEvent> findByShipmentId(UUID shipmentId, Pageable pageable);
}
