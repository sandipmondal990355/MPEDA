package com.mpeda.app.entity;

import com.mpeda.app.entity.enums.HaulStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "hauls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HaulEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "trip_id")
    private UUID tripId;

    @Column(name = "haul_no", nullable = false, length = 50)
    private String haulNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gear_id")
    private FishingGearEntity gear;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    @Column(name = "area_code", length = 50)
    private String areaCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private HaulStatus status = HaulStatus.OPEN;
}
