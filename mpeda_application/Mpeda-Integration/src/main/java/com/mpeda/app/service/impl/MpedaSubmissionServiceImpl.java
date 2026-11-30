package com.mpeda.app.service.impl;

import com.mpeda.app.dto.CreateSubmissionRequest;
import com.mpeda.app.dto.ExternalStatusResponse;
import com.mpeda.app.dto.HealthResponse;
import com.mpeda.app.dto.ReconciliationRequest;
import com.mpeda.app.dto.ReconciliationResponse;
import com.mpeda.app.dto.SubmissionAttemptPage;
import com.mpeda.app.dto.SubmissionResponse;
import com.mpeda.app.dto.WebhookRequest;
import com.mpeda.app.dto.WebhookResponse;
import com.mpeda.app.entity.ExternalStatusHistory;
import com.mpeda.app.entity.IntegrationEndpoint;
import com.mpeda.app.entity.IntegrationReconciliation;
import com.mpeda.app.entity.Submission;
import com.mpeda.app.entity.SubmissionAttempt;
import com.mpeda.app.entity.SubmissionPayload;
import com.mpeda.app.enums.PayloadFormat;
import com.mpeda.app.enums.SubmissionStatus;
import com.mpeda.app.exception.BadRequestException;
import com.mpeda.app.exception.ConflictException;
import com.mpeda.app.exception.ExternalIntegrationException;
import com.mpeda.app.exception.ResourceNotFoundException;
import com.mpeda.app.mapper.SubmissionMapper;
import com.mpeda.app.repository.ExternalStatusHistoryRepository;
import com.mpeda.app.repository.IntegrationEndpointRepository;
import com.mpeda.app.repository.IntegrationReconciliationRepository;
import com.mpeda.app.repository.SubmissionAttemptRepository;
import com.mpeda.app.repository.SubmissionPayloadRepository;
import com.mpeda.app.repository.SubmissionRepository;
import com.mpeda.app.service.MpedaSubmissionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * submit/retry are intentionally NOT @Transactional so the attempt row and FAILED status
 * are committed even when the portal call fails and a 502 is thrown.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpedaSubmissionServiceImpl implements MpedaSubmissionService {

    private static final int MAX_PAGE_SIZE = 100;

    /** endpoint_code of the row in integration_endpoints that holds the MPEDA submit URL. */
    private static final String SUBMIT_ENDPOINT_CODE = "MPEDA_SUBMIT";

    private final SubmissionRepository submissionRepository;
    private final SubmissionPayloadRepository payloadRepository;
    private final SubmissionAttemptRepository attemptRepository;
    private final ExternalStatusHistoryRepository statusHistoryRepository;
    private final IntegrationEndpointRepository endpointRepository;
    private final IntegrationReconciliationRepository reconciliationRepository;
    private final SubmissionMapper mapper;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    // 1. POST /submissions
    @Override
    @Transactional
    public SubmissionResponse create(CreateSubmissionRequest req) {
        Optional<Submission> existing = submissionRepository.findByIdempotencyKey(req.getIdempotencyKey());
        if (existing.isPresent()) {
            return mapper.toResponse(sameRequestOrThrow(existing.get(), req));
        }
        try {
            Submission s = new Submission();
            s.setSubmissionNo(generateSubmissionNo());
            s.setEntityType(req.getEntityType());
            s.setEntityId(req.getEntityId());
            s.setIdempotencyKey(req.getIdempotencyKey());
            s.setStatus(SubmissionStatus.CREATED);
            s = submissionRepository.saveAndFlush(s);

            SubmissionPayload p = new SubmissionPayload();
            p.setSubmission(s);
            p.setPayloadVersion(1);
            p.setFormat(PayloadFormat.JSON);
            p.setPayloadUri(req.getPayloadReference());
            p.setSha256(sha256(req.getPayloadReference()));
            payloadRepository.save(p);

            return mapper.toResponse(s);
        } catch (DataIntegrityViolationException e) {
            // concurrent request with the same idempotency key
            return submissionRepository.findByIdempotencyKey(req.getIdempotencyKey())
                    .map(s -> mapper.toResponse(sameRequestOrThrow(s, req)))
                    .orElseThrow(() -> new ConflictException("Duplicate submission"));
        }
    }

    // 2. POST /submissions/{id}/submit
    @Override
    public SubmissionResponse submit(UUID id) {
        Submission s = find(id);
        switch (s.getStatus()) {
            case SUBMITTED, ACKNOWLEDGED -> {
                return mapper.toResponse(s); // idempotent
            }
            case CREATED, QUEUED, RETRYING -> {
                return execute(s);
            }
            default -> throw new ConflictException(
                    "Submission in status " + s.getStatus() + " cannot be submitted; use retry");
        }
    }

    // 6. POST /submissions/{id}/retry
    @Override
    public SubmissionResponse retry(UUID id) {
        Submission s = find(id);
        switch (s.getStatus()) {
            case RETRYING, SUBMITTED, ACKNOWLEDGED -> {
                return mapper.toResponse(s); // idempotent
            }
            case FAILED -> {
                s.setStatus(SubmissionStatus.RETRYING);
                s = submissionRepository.save(s);
                return execute(s);
            }
            default -> throw new ConflictException(
                    "Only FAILED submissions can be retried (current: " + s.getStatus() + ")");
        }
    }

    // 3. GET /submissions/{id}
    @Override
    @Transactional(readOnly = true)
    public SubmissionResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    // 4. GET /submissions/{id}/attempts
    @Override
    @Transactional(readOnly = true)
    public SubmissionAttemptPage listAttempts(UUID id, int page, int size) {
        find(id);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "attemptNo"));
        return mapper.toPage(attemptRepository.findBySubmissionId(id, pageable));
    }

    // 5. GET /submissions/{id}/status
    @Override
    @Transactional(readOnly = true)
    public ExternalStatusResponse getExternalStatus(UUID id) {
        Submission s = find(id);
        ExternalStatusHistory h = statusHistoryRepository
                .findFirstBySubmissionIdOrderByReceivedAtDesc(id).orElse(null);
        return mapper.toStatusResponse(s, h);
    }

    // 7. POST /reconciliation
    @Override
    @Transactional
    public ReconciliationResponse reconcile(ReconciliationRequest req) {
        if (req.getDateFrom().isAfter(req.getDateTo())) {
            throw new BadRequestException("dateFrom must not be after dateTo");
        }
        List<Submission> submissions = submissionRepository
                .findByExternalReferenceIsNotNullAndCreatedAtBetween(req.getDateFrom(), req.getDateTo());

        List<ReconciliationResponse.Mismatch> mismatches = new ArrayList<>();
        for (Submission s : submissions) {
            Optional<ExternalStatusHistory> latest =
                    statusHistoryRepository.findFirstBySubmissionIdOrderByReceivedAtDesc(s.getId());
            if (latest.isEmpty()) {
                continue;
            }
            SubmissionStatus expected = mapExternalStatus(latest.get().getExternalStatus());
            if (expected != null && expected != s.getStatus()) {
                mismatches.add(new ReconciliationResponse.Mismatch(
                        s.getId(), s.getExternalReference(), s.getStatus().name(),
                        latest.get().getExternalStatus()));
            }
        }

        IntegrationReconciliation r = new IntegrationReconciliation();
        r.setRunAt(OffsetDateTime.now());
        r.setDateFrom(req.getDateFrom());
        r.setDateTo(req.getDateTo());
        r.setRecordsChecked(submissions.size());
        r.setMismatches(mismatches.size());
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("recordsChecked", submissions.size());
        details.put("mismatchCount", mismatches.size());
        details.put("mismatches", mismatches);
        r.setDetailsJson(details);
        r = reconciliationRepository.save(r);

        return ReconciliationResponse.builder()
                .id(r.getId()).runAt(r.getRunAt())
                .dateFrom(r.getDateFrom()).dateTo(r.getDateTo())
                .recordsChecked(r.getRecordsChecked()).mismatches(r.getMismatches())
                .details(mismatches).build();
    }

    // 8. GET /integration/health
    @Override
    @Transactional(readOnly = true)
    public HealthResponse health() {
        long active = endpointRepository.countByActiveTrue();
        boolean up = active > 0;
        return HealthResponse.builder()
                .status(up ? "UP" : "DOWN")
                .activeEndpoints(active)
                .checkedAt(OffsetDateTime.now())
                .message(up ? "MPEDA integration endpoints available" : "No active MPEDA integration endpoint")
                .build();
    }

    // 9. POST /webhooks/mpeda
    @Override
    @Transactional
    public WebhookResponse handleWebhook(WebhookRequest req) {
        Submission s = submissionRepository.findByExternalReference(req.getExternalReference())
                .orElseThrow(() -> new BadRequestException(
                        "Unknown externalReference: " + req.getExternalReference()));

        Optional<ExternalStatusHistory> last =
                statusHistoryRepository.findFirstBySubmissionIdOrderByReceivedAtDesc(s.getId());
        boolean duplicate = last.isPresent()
                && last.get().getExternalStatus().equalsIgnoreCase(req.getStatus())
                && Objects.equals(last.get().getMessage(), req.getMessage());

        if (!duplicate) { // idempotent: replayed callbacks are ignored
            ExternalStatusHistory h = new ExternalStatusHistory();
            h.setSubmission(s);
            h.setExternalStatus(req.getStatus().trim().toUpperCase());
            h.setMessage(trim(req.getMessage(), 1000));
            h.setReceivedAt(OffsetDateTime.now());
            statusHistoryRepository.save(h);

            SubmissionStatus mapped = mapExternalStatus(req.getStatus());
            if (mapped != null && s.getStatus() != mapped) {
                s.setStatus(mapped);
                if (mapped == SubmissionStatus.REJECTED) {
                    s.setLastErrorCode(trim(req.getStatus().toUpperCase(), 100));
                    s.setLastErrorMessage(trim(req.getMessage(), 1000));
                }
                s = submissionRepository.save(s);
            }
        }
        return WebhookResponse.builder().received(true).submissionId(s.getId()).status(s.getStatus()).build();
    }

    // ------------------------------------------------------------------ helpers

    private SubmissionResponse execute(Submission s) {
        SubmissionPayload payload = payloadRepository
                .findFirstBySubmissionIdOrderByPayloadVersionDesc(s.getId())
                .orElseThrow(() -> new ConflictException("No payload found for submission " + s.getId()));

        SubmissionAttempt attempt = new SubmissionAttempt();
        attempt.setSubmission(s);
        attempt.setAttemptNo((int) attemptRepository.countBySubmissionId(s.getId()) + 1);
        attempt.setStartedAt(OffsetDateTime.now());
        attempt.setSuccess(false);
        attempt = attemptRepository.save(attempt);

        try {
            PortalResult res = callPortal(s, payload);
            attempt.setHttpStatus(res.httpStatus());
            attempt.setResponseCode(trim(res.code(), 100));
            attempt.setResponseMessage(trim(res.message(), 1000));
            attempt.setCompletedAt(OffsetDateTime.now());

            if (res.accepted()) {
                attempt.setSuccess(true);
                attemptRepository.save(attempt);
                s.setStatus(SubmissionStatus.SUBMITTED);
                s.setExternalReference(res.externalReference());
                s.setLastErrorCode(null);
                s.setLastErrorMessage(null);
                return mapper.toResponse(submissionRepository.save(s));
            }

            attemptRepository.save(attempt);
            boolean rejected = res.httpStatus() >= 400 && res.httpStatus() < 500 && res.httpStatus() != 429;
            markFailed(s, rejected ? SubmissionStatus.REJECTED : SubmissionStatus.FAILED,
                    res.code() != null ? res.code() : "HTTP_" + res.httpStatus(), res.message());
            throw new ExternalIntegrationException("MPEDA portal did not accept the submission",
                    res.httpStatus(), res.code());
        } catch (ExternalIntegrationException e) {
            if (attempt.getCompletedAt() == null) { // network-level failure
                attempt.setCompletedAt(OffsetDateTime.now());
                attempt.setResponseCode(e.getExternalCode());
                attempt.setResponseMessage(trim(e.getMessage(), 1000));
                attemptRepository.save(attempt);
                markFailed(s, SubmissionStatus.FAILED, e.getExternalCode(), e.getMessage());
            }
            throw e;
        }
    }

    /** Adjust request body / response parsing to the real MPEDA contract. */
    private PortalResult callPortal(Submission s, SubmissionPayload p) {
        IntegrationEndpoint endpoint = endpointRepository
                .findByEndpointCodeAndActiveTrue(SUBMIT_ENDPOINT_CODE)
                .orElseThrow(() -> new ExternalIntegrationException(
                        "No active MPEDA endpoint configured: " + SUBMIT_ENDPOINT_CODE, null, "ENDPOINT_NOT_CONFIGURED"));
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("submissionNo", s.getSubmissionNo());
            body.put("entityType", s.getEntityType());
            body.put("entityId", s.getEntityId());
            body.put("payloadUri", p.getPayloadUri());
            body.put("payloadFormat", p.getFormat().toString());
            body.put("sha256", p.getSha256());

            HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(endpoint.getBaseUrl()))
                    .timeout(Duration.ofMillis(endpoint.getTimeoutMs()))
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", s.getIdempotencyKey())
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
            HttpResponse<String> res = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString());

            String code = null;
            String message = null;
            String ref = null;
            try {
                JsonNode n = objectMapper.readTree(res.body());
                code = text(n, "code");
                message = text(n, "message");
                ref = text(n, "externalReference");
                if (ref == null) {
                    ref = text(n, "referenceNo");
                }
            } catch (Exception ignored) {
                message = res.body() == null ? null : trim(res.body(), 500);
            }
            return new PortalResult(res.statusCode(), code, message, ref);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalIntegrationException("MPEDA call interrupted", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new ExternalIntegrationException("MPEDA call failed: " + e.getMessage(), e);
        }
    }

    private record PortalResult(int httpStatus, String code, String message, String externalReference) {
        boolean accepted() {
            return httpStatus >= 200 && httpStatus < 300
                    && externalReference != null && !externalReference.isBlank();
        }
    }

    private String text(JsonNode n, String field) {
        return n != null && n.hasNonNull(field) ? n.get(field).asText() : null;
    }

    private void markFailed(Submission s, SubmissionStatus status, String code, String message) {
        s.setStatus(status);
        s.setLastErrorCode(trim(code, 100));
        s.setLastErrorMessage(trim(message, 1000));
        submissionRepository.save(s);
    }

    private Submission find(UUID id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found: " + id));
    }

    private Submission sameRequestOrThrow(Submission s, CreateSubmissionRequest req) {
        if (!s.getEntityType().equals(req.getEntityType()) || !s.getEntityId().equals(req.getEntityId())) {
            throw new ConflictException("Idempotency key already used for a different entity: "
                    + req.getIdempotencyKey());
        }
        return s;
    }

    /** Map MPEDA's status vocabulary to the local enum. Adjust to the real MPEDA codes. */
    private SubmissionStatus mapExternalStatus(String external) {
        if (external == null) {
            return null;
        }
        return switch (external.trim().toUpperCase()) {
            case "ACKNOWLEDGED", "ACCEPTED", "APPROVED", "PROCESSED" -> SubmissionStatus.ACKNOWLEDGED;
            case "REJECTED", "DECLINED" -> SubmissionStatus.REJECTED;
            case "RECEIVED", "SUBMITTED", "PENDING", "IN_PROGRESS" -> SubmissionStatus.SUBMITTED;
            default -> null; // unknown: record history only
        };
    }

    private String generateSubmissionNo() {
        return "MPEDA-" + DateTimeFormatter.BASIC_ISO_DATE.format(OffsetDateTime.now()) + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String sha256(String value) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String trim(String v, int max) {
        return v == null ? null : (v.length() <= max ? v : v.substring(0, max));
    }
}