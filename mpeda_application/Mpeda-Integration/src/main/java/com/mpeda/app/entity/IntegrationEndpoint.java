package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "integration_endpoints",
        indexes = @Index(name = "idx_integration_endpoints_active", columnList = "active")
)
@Check(constraints = "timeout_ms > 0")
@Getter
@Setter
@NoArgsConstructor
public class IntegrationEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "endpoint_code", nullable = false, length = 80, unique = true)
    private String endpointCode;

    @Column(name = "base_url", nullable = false, length = 1000)
    private String baseUrl;

    @Column(name = "active", nullable = false)
    @ColumnDefault("true")
    private boolean active = true;

    /** Request timeout in milliseconds. */
    @Column(name = "timeout_ms", nullable = false)
    @ColumnDefault("30000")
    private Integer timeoutMs = 30000;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof IntegrationEndpoint e && id != null && id.equals(e.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}