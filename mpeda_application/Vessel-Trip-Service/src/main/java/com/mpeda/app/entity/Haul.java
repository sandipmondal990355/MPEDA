package com.mpeda.app.entity;

import com.mpeda.app.enums.HaulStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "hauls",
        indexes = {
                @Index(name = "ix_hauls_trip_id", columnList = "trip_id"),
                @Index(name = "ix_hauls_gear_id", columnList = "gear_id"),
                @Index(name = "ix_hauls_area_code", columnList = "area_code"),
                @Index(name = "ix_hauls_status", columnList = "status")
        }
)
@Check(constraints = "status IN ('OPEN','CLOSED')")
@Getter @Setter
public class Haul {

    public Haul() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_hauls_trip"))
    private Trip trip;

    @Column(name = "haul_no", nullable = false, length = 50)
    private String haulNo;

    /** Master gear ID; logical reference. */
    @Column(name = "gear_id")
    private UUID gearId;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    @Column(name = "area_code", length = 50)
    private String areaCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @ColumnDefault("'OPEN'")
    private HaulStatus status = HaulStatus.OPEN;

    @OneToMany(mappedBy = "haul", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HaulLocation> locations = new ArrayList<>();

    public void addLocation(HaulLocation location) {
        locations.add(location);
        location.setHaul(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Haul h && id != null && id.equals(h.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}