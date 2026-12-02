package com.mpeda.app.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Lifecycle status of an MPEDA integration submission")
public enum SubmissionStatus { CREATED, QUEUED, SUBMITTED, ACKNOWLEDGED, REJECTED, RETRYING, FAILED }