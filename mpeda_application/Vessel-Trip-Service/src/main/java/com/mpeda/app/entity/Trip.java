package com.mpeda.app.entity;

import com.mpeda.app.enums.TripStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "trips",
        uniqueConstraints = @UniqueConstraint(name = "ux_trips_trip_no", columnNames = "trip_no"),
        indexes = {
                @Index(name = "ix_trips_vessel_id", columnList = "vessel_id"),
                @Index(name = "ix_trips_master_user_id", columnList = "master_user_id"),
                @Index(name = "ix_trips_departure_at", columnList = "departure_at"),
                @Index(name = "ix_trips_arrival_at", columnList = "arrival_at"),
                @Index(name = "ix_trips_status", columnList = "status"),
                @Index(name = "ix_trips_fishing_area_code", columnList = "fishing_area_code")
        }
)
@Check(constraints = "status IN ('DRAFT','ACTIVE','ARRIVED','CLOSED','CANCELLED')")
@Getter
@Setter
public class Trip {

    public Trip() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "trip_no", nullable = false, length = 60, unique = true)
    private String tripNo;

    /** Master data vessel ID; logical reference. */
    @Column(name = "vessel_id", nullable = false)
    private UUID vesselId;

    /** Identity user ID; logical reference. */
    @Column(name = "master_user_id")
    private UUID masterUserId;

    /** Captain / master name as entered at trip start (snapshot; not re-read from Identity). */
    @Column(name = "captain_name", length = 150)
    private String captainName;

    /** Master harbour ID; logical reference. */
    @Column(name = "departure_port_id")
    private UUID departurePortId;

    @Column(name = "departure_at")
    private OffsetDateTime departureAt;

    @Column(name = "arrival_at")
    private OffsetDateTime arrivalAt;

    @Column(name = "expected_return_at")
    private OffsetDateTime expectedReturnAt;

    @Column(name = "departure_time")
    private LocalTime departureTime;

    @Column(name = "crew_member_size")
    private Integer crewMemberSize;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'DRAFT'")
    private TripStatus status = TripStatus.DRAFT;

    @Column(name = "fishing_area_code", length = 50)
    private String fishingAreaCode;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Haul> hauls = new ArrayList<>();

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TripEvent> events = new ArrayList<>();

    public void addHaul(Haul haul) {
        hauls.add(haul);
        haul.setTrip(this);
    }

    public void addEvent(TripEvent event) {
        events.add(event);
        event.setTrip(this);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Trip t && id != null && id.equals(t.id);
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}