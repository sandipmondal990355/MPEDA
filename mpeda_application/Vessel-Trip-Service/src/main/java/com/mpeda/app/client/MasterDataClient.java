package com.mpeda.app.client;

import com.mpeda.app.dto.client.HarbourDto;
import com.mpeda.app.dto.client.MasterApiResponse;
import com.mpeda.app.dto.client.MasterPagedResponse;
import com.mpeda.app.dto.client.VesselDto;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ExternalServiceException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.security.ServiceTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

/** Calls Master-Data-Service for harbour and vessel details. */
@Slf4j
@Component
public class MasterDataClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    public MasterDataClient(RestClient restClient,
                            @Value("${services.master-data.url:http://localhost:8082}") String baseUrl,
                            ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.tokenProvider = tokenProvider;
    }

    /** GET /api/v1/harbours/{id} */
    public HarbourDto getHarbourById(UUID harbourId) {
        try {
            MasterApiResponse<HarbourDto> response = restClient.get()
                    .uri(baseUrl + "/api/v1/harbours/{id}", harbourId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(s -> s.value() == 404, (req, resp) -> {
                        throw ResourceNotFoundException.of("Harbour", harbourId);
                    })
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Master-Data-Service returned status " + resp.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<MasterApiResponse<HarbourDto>>() {});
            if (response == null || response.getData() == null) {
                throw ResourceNotFoundException.of("Harbour", harbourId);
            }
            return response.getData();
        } catch (ResourceNotFoundException | ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch harbour {}: {}", harbourId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Master-Data-Service at " + baseUrl, ex);
        }
    }

    /** GET /api/v1/harbours?search=name, then exact (case-insensitive) match on name or code. */
    public HarbourDto findHarbourByName(String name) {
        try {
            MasterApiResponse<MasterPagedResponse<HarbourDto>> response = restClient.get()
                    .uri(baseUrl + "/api/v1/harbours?search={name}&page=0&size=50", name)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Master-Data-Service returned status " + resp.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<MasterApiResponse<MasterPagedResponse<HarbourDto>>>() {});

            List<HarbourDto> candidates = (response == null || response.getData() == null
                    || response.getData().getContent() == null) ? List.of() : response.getData().getContent();

            List<HarbourDto> exact = candidates.stream()
                    .filter(h -> name.equalsIgnoreCase(h.getName()) || name.equalsIgnoreCase(h.getCode()))
                    .toList();

            if (exact.isEmpty()) {
                throw new ResourceNotFoundException("Harbour not found with name/code: " + name);
            }
            if (exact.size() > 1) {
                throw new BadRequestException("More than one harbour matches '" + name + "'. Please use homePortId.");
            }
            return exact.get(0);
        } catch (ResourceNotFoundException | BadRequestException | ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to search harbour '{}': {}", name, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Master-Data-Service at " + baseUrl, ex);
        }
    }

    /** GET /api/v1/vessels/{id} */
    public VesselDto getVesselById(UUID vesselId) {
        try {
            MasterApiResponse<VesselDto> response = restClient.get()
                    .uri(baseUrl + "/api/v1/vessels/{id}", vesselId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(s -> s.value() == 404, (req, resp) -> {
                        throw ResourceNotFoundException.of("Vessel", vesselId);
                    })
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Master-Data-Service returned status " + resp.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<MasterApiResponse<VesselDto>>() {});
            return response == null ? null : response.getData();
        } catch (ResourceNotFoundException | ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch vessel {}: {}", vesselId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Master-Data-Service at " + baseUrl, ex);
        }
    }
}
