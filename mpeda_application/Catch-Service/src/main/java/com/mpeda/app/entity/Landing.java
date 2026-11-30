package com.mpeda.app.entity;

import com.mpeda.app.enums.LandingStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "landings",
        indexes = {
                @Index(name = "ix_landings_trip_id", columnList = "trip_id"),
                @Index(name = "ix_landings_landing_centre_id", columnList = "landing_centre_id"),
                @Index(name = "ix_landings_landed_at", columnList = "landed_at"),
                @Index(name = "ix_landings_status", columnList = "status")
        }
)
@Check(constraints = "status IN ('OPEN','CLOSED','REJECTED')")
@Getter @Setter @NoArgsConstructor
public class Landing {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Trip ID; logical reference. */
    @Column(name = "trip_id", nullable = false)
    private UUID tripId;

    /** Landing centre ID; logical reference. */
    @Column(name = "landing_centre_id", nullable = false)
    private UUID landingCentreId;

    @Column(name = "landed_at", nullable = false)
    private OffsetDateTime landedAt;

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @ColumnDefault("'OPEN'")
    private LandingStatus status = LandingStatus.OPEN;

    @OneToMany(mappedBy = "landing", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<LandingItem> items = new ArrayList<>();

    public void addItem(LandingItem item) {
        items.add(item);
        item.setLanding(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Landing l && id != null && id.equals(l.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}