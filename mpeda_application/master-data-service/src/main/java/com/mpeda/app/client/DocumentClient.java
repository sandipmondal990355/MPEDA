package com.mpeda.app.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.security.ServiceTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.mpeda.app.dto.response.VesselDocumentDto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * REST Client for communicating with Document-Service to retrieve certificate/document counts.
 * Fails gracefully (returns null/0) so vessel trip and catch reporting is never blocked if
 * document service is unavailable.
 */
@Slf4j
@Component
public class DocumentClient {

    /** Jackson 2 mapper used to parse responses (RestClient's own converter cannot bind com.fasterxml JsonNode). */
    private static final ObjectMapper JSON = new ObjectMapper();

    private final RestClient restClient;
    private final String baseUrl;
    private final ServiceTokenProvider tokenProvider;

    public DocumentClient(
            RestClient restClient,
            @Value("${services.document.url:http://localhost:8085}") String baseUrl,
            ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Attempts to fetch total active certificates/documents for a vessel resource.
     *
     * @param vesselId Vessel UUID
     * @return count of documents or null if unreachable
     */
    public Long getCertificateCountByVesselId(UUID vesselId) {
        try {
            JsonNode response = fetchJson(
                    baseUrl + "/api/v1/documents/resource/VESSEL_SERVICE/{resourceId}",
                    tokenProvider.resolveAuthorizationHeader(), vesselId.toString());

            if (response != null && response.has("data") && response.get("data").isArray()) {
                return (long) response.get("data").size();
            }
        } catch (Exception ex) {
            log.debug("Document service not available or returned error for vesselId {}: {}", vesselId, ex.getMessage());
        }
        return null;
    }

    /**
     * Fetches all active documents stored with resourceId = vesselId (any resource type / category).
     * Uses an internal ADMIN service token because the endpoint is restricted to ADMIN / SUPER_ADMIN.
     * Fails gracefully: returns an empty list if the document service is unavailable.
     */
    public List<VesselDocumentDto> getDocumentsByVesselId(UUID vesselId) {
        List<VesselDocumentDto> documents = new ArrayList<>();
        try {
            JsonNode response = fetchJson(
                    baseUrl + "/api/v1/documents/resource/{resourceId}",
                    tokenProvider.generateInternalAdminToken(), vesselId.toString());

            if (response != null && response.has("data") && response.get("data").isArray()) {
                for (JsonNode doc : response.get("data")) {
                    String id = doc.path("id").asText(null);
                    documents.add(VesselDocumentDto.builder()
                            .documentId(id != null ? UUID.fromString(id) : null)
                            .originalFileName(doc.path("originalFileName").asText(null))
                            .contentType(doc.path("contentType").asText(null))
                            .documentCategory(doc.path("documentCategory").asText(null))
                            .viewUrl(doc.path("viewUrl").asText(null))
                            .downloadUrl(doc.path("downloadUrl").asText(null))
                            .build());
                }
            }
        } catch (Exception ex) {
            log.warn("Could not fetch documents for vesselId {}: {}", vesselId, ex.getMessage());
        }
        return documents;
    }

    /** GETs the URL as raw text and parses it with Jackson 2, avoiding RestClient JsonNode binding. */
    private JsonNode fetchJson(String uriTemplate, String authorization, Object... uriVars) throws Exception {
        String body = restClient.get()
                .uri(uriTemplate, uriVars)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(String.class);
        return body == null || body.isBlank() ? null : JSON.readTree(body);
    }
}
