package com.mpeda.app.controller;

import com.mpeda.app.dto.CreateSubmissionRequest;
import com.mpeda.app.dto.ExternalStatusResponse;
import com.mpeda.app.dto.HealthResponse;
import com.mpeda.app.dto.ReconciliationRequest;
import com.mpeda.app.dto.ReconciliationResponse;
import com.mpeda.app.dto.SubmissionAttemptPage;
import com.mpeda.app.dto.SubmissionResponse;
import com.mpeda.app.dto.WebhookRequest;
import com.mpeda.app.dto.WebhookResponse;
import com.mpeda.app.service.MpedaSubmissionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MpedaSubmissionController {

    private final MpedaSubmissionService service;

    // 1. Create MPEDA submission job
    @PostMapping("/submissions")
    public ResponseEntity<SubmissionResponse> create(@Valid @RequestBody CreateSubmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    // 2. Submit to MPEDA portal
    @PostMapping("/submissions/{id}/submit")
    public ResponseEntity<SubmissionResponse> submit(@PathVariable UUID id) {
        return ResponseEntity.accepted().body(service.submit(id));
    }

    // 3. Get submission
    @GetMapping("/submissions/{id}")
    public ResponseEntity<SubmissionResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(service.get(id));
    }

    // 4. List submission attempts
    @GetMapping("/submissions/{id}/attempts")
    public ResponseEntity<SubmissionAttemptPage> attempts(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(service.listAttempts(id, page, size));
    }

    // 5. Get external status
    @GetMapping("/submissions/{id}/status")
    public ResponseEntity<ExternalStatusResponse> status(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getExternalStatus(id));
    }

    // 6. Retry failed submission
    @PostMapping("/submissions/{id}/retry")
    public ResponseEntity<SubmissionResponse> retry(@PathVariable UUID id) {
        return ResponseEntity.accepted().body(service.retry(id));
    }

    // 7. Reconcile local vs MPEDA status
    @PostMapping("/reconciliation")
    public ResponseEntity<ReconciliationResponse> reconcile(@Valid @RequestBody ReconciliationRequest request) {
        return ResponseEntity.ok(service.reconcile(request));
    }

    // 8. Integration health (200 when UP, 503 when DOWN)
    @GetMapping("/integration/health")
    public ResponseEntity<HealthResponse> health() {
        HealthResponse health = service.health();
        HttpStatus status = "UP".equals(health.getStatus()) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(health);
    }

    // 9. Receive MPEDA callback
    @PostMapping("/webhooks/mpeda")
    public ResponseEntity<WebhookResponse> webhook(@Valid @RequestBody WebhookRequest request) {
        return ResponseEntity.ok(service.handleWebhook(request));
    }
}