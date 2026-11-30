package com.mpeda.app.mapper;

import com.mpeda.app.dto.ExternalStatusResponse;
import com.mpeda.app.dto.SubmissionAttemptPage;
import com.mpeda.app.dto.SubmissionAttemptResponse;
import com.mpeda.app.dto.SubmissionResponse;
import com.mpeda.app.entity.ExternalStatusHistory;
import com.mpeda.app.entity.Submission;
import com.mpeda.app.entity.SubmissionAttempt;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class SubmissionMapper {

    public SubmissionResponse toResponse(Submission s) {
        return SubmissionResponse.builder()
                .id(s.getId())
                .submissionNo(s.getSubmissionNo())
                .entityType(s.getEntityType())
                .entityId(s.getEntityId())
                .idempotencyKey(s.getIdempotencyKey())
                .status(s.getStatus())
                .externalReference(s.getExternalReference())
                .lastErrorCode(s.getLastErrorCode())
                .lastErrorMessage(s.getLastErrorMessage())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    public SubmissionAttemptResponse toResponse(SubmissionAttempt a) {
        return SubmissionAttemptResponse.builder()
                .id(a.getId())
                .submissionId(a.getSubmission() == null ? null : a.getSubmission().getId())
                .attemptNo(a.getAttemptNo())
                .startedAt(a.getStartedAt())
                .completedAt(a.getCompletedAt())
                .httpStatus(a.getHttpStatus())
                .responseCode(a.getResponseCode())
                .responseMessage(a.getResponseMessage())
                .success(a.isSuccess())
                .build();
    }

    public SubmissionAttemptPage toPage(Page<SubmissionAttempt> page) {
        return SubmissionAttemptPage.builder()
                .content(page.getContent().stream().map(this::toResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }

    public ExternalStatusResponse toStatusResponse(Submission s, ExternalStatusHistory h) {
        return ExternalStatusResponse.builder()
                .submissionId(s.getId())
                .localStatus(s.getStatus())
                .externalReference(s.getExternalReference())
                .externalStatus(h == null ? null : h.getExternalStatus())
                .message(h == null ? null : h.getMessage())
                .receivedAt(h == null ? null : h.getReceivedAt())
                .build();
    }
}