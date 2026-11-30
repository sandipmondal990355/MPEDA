package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "integration_reconciliation",
        indexes = @Index(name = "idx_integration_reconciliation_run_at", columnList = "run_at")
)
@Check(constraints = "records_checked >= 0 AND mismatches >= 0")
@Getter
@Setter
@NoArgsConstructor
public class IntegrationReconciliation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @CreationTimestamp
    @Column(name = "run_at", nullable = false, updatable = false)
    private OffsetDateTime runAt;

    @Column(name = "date_from", nullable = false)
    private OffsetDateTime dateFrom;

    @Column(name = "date_to", nullable = false)
    private OffsetDateTime dateTo;

    @Column(name = "records_checked", nullable = false)
    @ColumnDefault("0")
    private Integer recordsChecked = 0;

    @Column(name = "mismatches", nullable = false)
    @ColumnDefault("0")
    private Integer mismatches = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details_json", columnDefinition = "jsonb")
    private Map<String, Object> detailsJson;

    @Override
    public boolean equals(Object o) {
        return o instanceof IntegrationReconciliation r && id != null && id.equals(r.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}