package com.mpeda.app.entity;

import com.mpeda.app.enums.CatchStatus;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.*;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "catch_records",
        uniqueConstraints = {
                @UniqueConstraint(name = "ux_catch_records_catch_no", columnNames = "catch_no"),
                @UniqueConstraint(name = "ux_catch_records_client_tx", columnNames = "client_transaction_id")
        },
        indexes = {
                @Index(name = "ix_catch_records_trip_id", columnList = "trip_id"),
                @Index(name = "ix_catch_records_haul_id", columnList = "haul_id"),
                @Index(name = "ix_catch_records_species_id", columnList = "species_id"),
                @Index(name = "ix_catch_records_fishing_area_code", columnList = "fishing_area_code"),
                @Index(name = "ix_catch_records_status", columnList = "status")
        }
)
@Check(constraints = "quantity > 0 AND status IN ('DRAFT','SUBMITTED','VALIDATED','ALLOCATED','CLOSED','REJECTED')")
@Getter
@Setter
@NoArgsConstructor
public class CatchRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Business catch number. */
    @Column(name = "catch_no", nullable = false, length = 60, unique = true)
    private String catchNo;

    /** Trip ID; logical reference. */
    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    /** Haul ID; logical reference. */
    @Column(name = "haul_id")
    private UUID haulId;

    /** Master species ID; logical reference. */
    @Column(name = "species_id", nullable = false)
    private UUID speciesId;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit", nullable = false, length = 20)
    @ColumnDefault("'KG'")
    private String unit = "KG";

    @Column(name = "fishing_area_code", length = 50)
    private String fishingAreaCode;

    @Column(name = "caught_at")
    private OffsetDateTime caughtAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'DRAFT'")
    private CatchStatus status = CatchStatus.DRAFT;

    /** Offline idempotency key (unique; nullable). */
    @Column(name = "client_transaction_id", length = 100, unique = true)
    private String clientTransactionId;

    @Column(name = "total_box")
    private Integer totalBox;

    @Column(name = "estimated_box_weight", precision = 14, scale = 3)
    private BigDecimal estimatedBoxWeight;

    @Column(name = "presentation", length = 100)
    private String presentation;

    @Column(name = "catch_date")
    private LocalDate catchDate;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "fishing_gear", columnDefinition = "uuid[]", nullable = false)
    private List<UUID> fishingGear = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "catchRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<CatchLocation> locations = new ArrayList<>();

    public void addLocation(CatchLocation location) {
        locations.add(location);
        location.setCatchRecord(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CatchRecord c && id != null && id.equals(c.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}