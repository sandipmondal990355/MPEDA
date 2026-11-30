package com.mpeda.app.client;

import com.mpeda.app.dto.client.IdentityUserDto;
import com.mpeda.app.dto.client.MasterApiResponse;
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

import java.util.UUID;

/** Calls Identity-Service for user details (master / captain name). */
@Slf4j
@Component
public class IdentityClient {

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    public IdentityClient(RestClient restClient,
                          @Value("${services.identity.url:http://localhost:8081}") String baseUrl,
                          ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.tokenProvider = tokenProvider;
    }

    /** GET /api/v1/user-management/{id} */
    public IdentityUserDto getUserById(UUID userId) {
        try {
            MasterApiResponse<IdentityUserDto> response = restClient.get()
                    .uri(baseUrl + "/api/v1/user-management/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .retrieve()
                    .onStatus(s -> s.value() == 404, (req, resp) -> {
                        throw ResourceNotFoundException.of("User", userId);
                    })
                    .onStatus(HttpStatusCode::isError, (req, resp) -> {
                        throw new ExternalServiceException("Identity-Service returned status " + resp.getStatusCode());
                    })
                    .body(new ParameterizedTypeReference<MasterApiResponse<IdentityUserDto>>() {});
            return response == null ? null : response.getData();
        } catch (ResourceNotFoundException | ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to fetch user {}: {}", userId, ex.getMessage());
            throw new ExternalServiceException("Failed to reach Identity-Service at " + baseUrl, ex);
        }
    }
}
