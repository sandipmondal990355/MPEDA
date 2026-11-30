package com.mpeda.app.service;

import com.mpeda.app.dto.HomePortLandingResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LandingService {

    /**
     * Today's landings for a home port: total count plus the landed trips with vessel and master name.
     * Provide homePortId or homePortName (id wins if both are given).
     */
    HomePortLandingResponse getTodaysLandings(UUID homePortId, String homePortName, Pageable pageable);
}
