//package com.mpeda.app.client;
//
//import com.mpeda.app.dto.client.ExternalTripDto;
//import com.mpeda.app.dto.client.ExternalTripPageResponse;
//import com.mpeda.app.exception.ExternalServiceException;
//import com.mpeda.app.exception.ResourceNotFoundException;
//import com.mpeda.app.security.ServiceTokenProvider;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpStatusCode;
//import org.springframework.stereotype.Component;
//import org.springframework.web.client.HttpClientErrorException;
//import org.springframework.web.client.RestClient;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.UUID;
//
///**
// * REST Client for communicating with Vessel-Trip-Service.
// */
//@Slf4j
//@Component
//public class VesselTripClient {
//
//    private final RestClient restClient;
//    private final String baseUrl;
//    private final ServiceTokenProvider tokenProvider;
//
//    public VesselTripClient(
//            RestClient restClient,
//            @Value("${services.vessel-trip.url:http://localhost:8083}") String baseUrl,
//            ServiceTokenProvider tokenProvider) {
//        this.restClient = restClient;
//        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
//        this.tokenProvider = tokenProvider;
//    }
//
//    /**
//     * Retrieves all trips for a given vessel ID from Vessel-Trip-Service.
//     * Handles pagination automatically to accumulate all trips.
//     *
//     * @param vesselId Master data vessel ID
//     * @return List of ExternalTripDto
//     */
//    public List<ExternalTripDto> getTripsByVesselId(UUID vesselId) {
//        log.debug("Fetching trips for vesselId {} from {}", vesselId, baseUrl);
//        List<ExternalTripDto> allTrips = new ArrayList<>();
//        int page = 0;
//        int size = 100;
//        int maxPages = 20; // safety ceiling
//
//        try {
//            while (page < maxPages) {
//                final int currentPage = page;
//                ExternalTripPageResponse response = restClient.get()
//                        .uri(baseUrl + "/api/v1/trips?vesselId={vesselId}&page={page}&size={size}",
//                                vesselId, currentPage, size)
//                        .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
//                        .retrieve()
//                        .onStatus(HttpStatusCode::isError, (req, resp) -> {
//                            throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
//                        })
//                        .body(ExternalTripPageResponse.class);
//
//                if (response == null || response.getContent() == null || response.getContent().isEmpty()) {
//                    break;
//                }
//
//                allTrips.addAll(response.getContent());
//
//                if (response.isLast() || allTrips.size() >= response.getTotalElements()) {
//                    break;
//                }
//                page++;
//            }
//        } catch (ExternalServiceException ex) {
//            throw ex;
//        } catch (Exception ex) {
//            log.error("Failed to fetch trips from Vessel-Trip-Service for vesselId {}: {}", vesselId, ex.getMessage());
//            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
//        }
//
//        log.info("Retrieved {} trips for vesselId {}", allTrips.size(), vesselId);
//        return allTrips;
//    }
//
//    /**
//     * Checks whether a vessel has at least one trip in the given status in Vessel-Trip-Service.
//     * Uses the trip search endpoint with size=1, so only the total count is needed.
//     *
//     * @param vesselId Master data vessel ID
//     * @param status   Trip status, e.g. ACTIVE
//     * @return true if at least one trip exists with that status
//     */
//    public boolean existsTripByVesselIdAndStatus(UUID vesselId, String status) {
//        log.debug("Checking {} trips for vesselId {} from {}", status, vesselId, baseUrl);
//        try {
//            ExternalTripPageResponse response = restClient.get()
//                    .uri(baseUrl + "/api/v1/trips?vesselId={vesselId}&status={status}&page=0&size=1",
//                            vesselId, status)
//                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
//                    .retrieve()
//                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
//                        throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
//                    })
//                    .body(ExternalTripPageResponse.class);
//            return response != null && response.getTotalElements() > 0;
//        } catch (ExternalServiceException ex) {
//            throw ex;
//        } catch (Exception ex) {
//            log.error("Failed to check {} trips for vesselId {}: {}", status, vesselId, ex.getMessage());
//            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
//        }
//    }
//
//    /**
//     * Retrieves a single trip by ID from Vessel-Trip-Service.
//     *
//     * @param tripId Trip UUID
//     * @return ExternalTripDto
//     */
//    public ExternalTripDto getTripById(UUID tripId) {
//        log.debug("Fetching trip {} from {}", tripId, baseUrl);
//        try {
//            return restClient.get()
//                    .uri(baseUrl + "/api/v1/trips/{tripId}", tripId)
//                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
//                    .retrieve()
//                    .onStatus(status -> status.value() == 404, (req, resp) -> {
//                        throw new ResourceNotFoundException("Trip not found with ID: " + tripId);
//                    })
//                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
//                        throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
//                    })
//                    .body(ExternalTripDto.class);
//        } catch (ResourceNotFoundException | ExternalServiceException ex) {
//            throw ex;
//        } catch (Exception ex) {
//            log.error("Failed to fetch trip {} from Vessel-Trip-Service: {}", tripId, ex.getMessage());
//            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
//        }
//    }
//}
//

package com.mpeda.app.client;

import com.mpeda.app.dto.client.ExternalTripDto;
import com.mpeda.app.dto.client.ExternalTripPageResponse;
import com.mpeda.app.exception.ExternalServiceException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.security.ServiceTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * REST Client for communicating with Vessel-Trip-Service.
 */
@Slf4j
@Component
public class VesselTripClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    public VesselTripClient(
            RestClient restClient,
            @Value("${services.vessel-trip.url:http://localhost:8083}") String baseUrl,
            ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Retrieves all trips for a given vessel ID from Vessel-Trip-Service.
     * Handles pagination automatically to accumulate all trips.
     *
     * @param vesselId Master data vessel ID
     * @return List of ExternalTripDto
     */
    public List<ExternalTripDto> getTripsByVesselId(UUID vesselId) {
        log.debug("Fetching trips for vesselId {} from {}", vesselId, baseUrl);
        List<ExternalTripDto> allTrips = new ArrayList<>();
        int page = 0;
        int size = 100;
        int maxPages = 20; // safety ceiling

        try {
            while (page < maxPages) {
                final int currentPage = page;
                ExternalTripPageResponse response = restClient.get()
                        .uri(baseUrl + "/api/v1/trips?vesselId={vesselId}&page={page}&size={size}",
                                vesselId, currentPage, size)
                        .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, (req, resp) -> {
                            throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
                        })
                        .body(ExternalTripPageResponse.class);

                if (response == null || response.getContent() == null || response.getContent().isEmpty()) {
                    break;
                }

                allTrips.addAll(response.getContent());

                if (response.isLast() || allTrips.size() >= response.getTotalElements()) {
                    break;
                }
                page++;
            }
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch trips from Vessel-Trip-Service for vesselId {}: {}", vesselId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
        }

        log.info("Retrieved {} trips for vesselId {}", allTrips.size(), vesselId);
        return allTrips;
    }

    /**
     * Checks whether a vessel has at least one trip in the given status in Vessel-Trip-Service.
     * Uses the trip search endpoint with size=1, so only the total count is needed.
     *
     * @param vesselId Master data vessel ID
     * @param status   Trip status, e.g. ACTIVE
     * @return true if at least one trip exists with that status
     */
    public boolean existsTripByVesselIdAndStatus(UUID vesselId, String status) {
        log.debug("Checking {} trips for vesselId {} from {}", status, vesselId, baseUrl);
        try {
            ExternalTripPageResponse response = restClient.get()
                    .uri(baseUrl + "/api/v1/trips?vesselId={vesselId}&status={status}&page=0&size=1",
                            vesselId, status)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
                    })
                    .body(ExternalTripPageResponse.class);
            return response != null && response.getTotalElements() > 0;
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to check {} trips for vesselId {}: {}", status, vesselId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Total number of trips of a vessel (size=1 page, only totalElements is read).
     */
    public long countTripsByVesselId(UUID vesselId) {
        try {
            ExternalTripPageResponse response = restClient.get()
                    .uri(baseUrl + "/api/v1/trips?vesselId={vesselId}&page=0&size=1", vesselId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
                    })
                    .body(ExternalTripPageResponse.class);
            return response != null ? response.getTotalElements() : 0L;
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to count trips for vesselId {}: {}", vesselId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Retrieves a single trip by ID from Vessel-Trip-Service.
     *
     * @param tripId Trip UUID
     * @return ExternalTripDto
     */
    public ExternalTripDto getTripById(UUID tripId) {
        log.debug("Fetching trip {} from {}", tripId, baseUrl);
        try {
            return restClient.get()
                    .uri(baseUrl + "/api/v1/trips/{tripId}", tripId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (req, resp) -> {
                        throw new ResourceNotFoundException("Trip not found with ID: " + tripId);
                    })
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Vessel-Trip-Service returned status " + resp.getStatusCode());
                    })
                    .body(ExternalTripDto.class);
        } catch (ResourceNotFoundException | ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch trip {} from Vessel-Trip-Service: {}", tripId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Vessel-Trip-Service at " + baseUrl + ": " + ex.getMessage(), ex);
        }
    }
}

