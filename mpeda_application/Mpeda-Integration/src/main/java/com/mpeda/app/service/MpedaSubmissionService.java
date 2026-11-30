package com.mpeda.app.service;

import com.mpeda.app.dto.*;

import java.util.UUID;

public interface MpedaSubmissionService {

    SubmissionResponse create(CreateSubmissionRequest request);

    SubmissionResponse submit(UUID id);

    SubmissionResponse get(UUID id);

    SubmissionAttemptPage listAttempts(UUID id, int page, int size);

    ExternalStatusResponse getExternalStatus(UUID id);

    SubmissionResponse retry(UUID id);

    ReconciliationResponse reconcile(ReconciliationRequest request);

    HealthResponse health();

    WebhookResponse handleWebhook(WebhookRequest request);
}