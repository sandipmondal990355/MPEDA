package com.mpeda.app.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "catch_locations",
        indexes = {
                @Index(name = "ix_catch_locations_catch_id", columnList = "catch_id"),
                @Index(name = "ix_catch_locations_captured_at", columnList = "captured_at")
        }
)
@Check(constraints = "latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180")
@Getter @Setter @NoArgsConstructor
public class CatchLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "catch_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_catch_locations_catch"))
    private CatchRecord catchRecord;

    @NotNull
    @DecimalMin("-90") @DecimalMax("90")
    @Column(name = "latitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @NotNull
    @DecimalMin("-180") @DecimalMax("180")
    @Column(name = "longitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @NotNull
    @Column(name = "captured_at", nullable = false)
    private OffsetDateTime capturedAt;

    @Override
    public boolean equals(Object o) {
        return o instanceof CatchLocation l && id != null && id.equals(l.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}