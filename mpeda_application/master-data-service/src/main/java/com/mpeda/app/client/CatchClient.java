package com.mpeda.app.client;

import com.mpeda.app.dto.client.ExternalCatchPageResponse;
import com.mpeda.app.exception.ExternalServiceException;
import com.mpeda.app.security.ServiceTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

/**
 * REST Client for communicating with Catch-Service.
 */
@Slf4j
@Component
public class CatchClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    public CatchClient(
            RestClient restClient,
            @Value("${services.catch.url:http://localhost:8084}") String baseUrl,
            ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Retrieves the count of catch records for a specific trip ID from Catch-Service.
     * Uses page size 1 to fetch only metadata and totalElements count.
     *
     * @param tripId Trip UUID
     * @return Total count of catch records for that trip
     */
    public long getCatchRecordCountByTripId(UUID tripId) {
        log.debug("Fetching catch count for tripId {} from {}", tripId, baseUrl);
        try {
            ExternalCatchPageResponse response = restClient.get()
                    .uri(baseUrl + "/api/v1/catches?tripId={tripId}&page=0&size=1", tripId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Catch-Service returned status " + resp.getStatusCode());
                    })
                    .body(ExternalCatchPageResponse.class);

            if (response != null) {
                return response.getTotalElements();
            }
            return 0L;
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch catch records for tripId {}: {}", tripId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Catch-Service at " + baseUrl + ": " + ex.getMessage(), ex);
        }
    }
}

