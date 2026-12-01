package com.mpeda.app.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mpeda.app.security.ServiceTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.mpeda.app.dto.response.VesselDocumentDto;

import java.util.Map;
import java.util.Optional;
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

    private static final String RESOURCE_TYPE = "VESSEL_SERVICE";
    private static final String SIGNATURE_CATEGORY = "OWNER_SIGNATURE";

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
     * Fetches the owner's signature document stored against a vessel (resourceId = vesselId):
     * POST /api/v1/documents/resource/filter  {resourceType, resourceId, documentCategory}.
     * <p>
     * The caller's (CAPTAIN) token is forwarded. For a CAPTAIN, Document-Service returns the OWNER_SIGNATURE
     * document(s) of the resourceId regardless of who uploaded them. If several exist, the latest is used.
     * Fails gracefully: returns empty if the document service is unavailable or has no signature.
     */
    public Optional<VesselDocumentDto> getOwnerSignatureDocument(UUID vesselId) {
        try {
            String payload = JSON.writeValueAsString(Map.of(
                    "resourceType", RESOURCE_TYPE,
                    "resourceId", vesselId.toString(),
                    "documentCategory", SIGNATURE_CATEGORY));

            String body = restClient.post()
                    .uri(baseUrl + "/api/v1/documents/resource/filter")
                    .header(HttpHeaders.AUTHORIZATION, tokenProvider.resolveAuthorizationHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode response = body == null || body.isBlank() ? null : JSON.readTree(body);
            if (response == null || !response.path("data").isArray() || response.get("data").isEmpty()) {
                log.info("No {} document found for vesselId {}", SIGNATURE_CATEGORY, vesselId);
                return Optional.empty();
            }

            JsonNode latest = null;
            for (JsonNode doc : response.get("data")) {
                if (latest == null || doc.path("updatedAt").asText("").compareTo(latest.path("updatedAt").asText("")) > 0) {
                    latest = doc;
                }
            }
            String id = latest.path("id").asText(null);
            return Optional.of(VesselDocumentDto.builder()
                    .documentId(id != null ? UUID.fromString(id) : null)
                    .originalFileName(latest.path("originalFileName").asText(null))
                    .contentType(latest.path("contentType").asText(null))
                    .documentCategory(latest.path("documentCategory").asText(null))
                    .viewUrl(latest.path("viewUrl").asText(null))
                    .downloadUrl(latest.path("downloadUrl").asText(null))
                    .build());
        } catch (Exception ex) {
            log.warn("Could not fetch signature document for vesselId {}: {}", vesselId, ex.getMessage());
            return Optional.empty();
        }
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
