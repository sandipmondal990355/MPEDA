package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.ColumnTransformer;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "report_runs")
@Getter
@Setter
@NoArgsConstructor
public class ReportRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "report_definition_id", nullable = false)
    private UUID reportDefinitionId;

    @Column(name = "requested_by", nullable = false)
    private UUID requestedBy;

    @Column(name = "parameters_json", columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String parametersJson;

    /** QUEUED, RUNNING, COMPLETED or FAILED. */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "QUEUED";

    @Column(name = "file_uri", length = 1000)
    private String fileUri;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;
}
