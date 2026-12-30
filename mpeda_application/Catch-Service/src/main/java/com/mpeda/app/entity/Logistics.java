package com.mpeda.app.entity;

import com.mpeda.app.dto.logistics.LogisticsLotItem;
import com.mpeda.app.enums.TransportationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "logistics",
        indexes = {
                @Index(name = "ix_logistics_agent_id", columnList = "agent_id"),
                @Index(name = "ix_logistics_exporter_id", columnList = "exporter_id"),
                @Index(name = "ix_logistics_vehicle_id", columnList = "vehicle_id"),
                @Index(name = "ix_logistics_plant_id", columnList = "plant_id"),
                @Index(name = "ix_logistics_status", columnList = "status"),
                @Index(name = "ix_logistics_assigned_at", columnList = "assigned_at")
        }
)
@Check(constraints = "status IN ('ASSIGNED', 'RECEIVED', 'CANCELED')")
@Getter
@Setter
@NoArgsConstructor
public class Logistics {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "exporter_id", nullable = false)
    private UUID exporterId;

    @Column(name = "exporter_name", nullable = false, length = 255)
    private String exporterName;

    @Column(name = "mobile_number", nullable = false, length = 20)
    private String mobileNumber;

    @Column(name = "vehicle_id", nullable = false)
    private UUID vehicleId;

    @Column(name = "registration_number", nullable = false, length = 100)
    private String registrationNumber;

    @Column(name = "vehicle_details", nullable = false, length = 255)
    private String vehicleDetails;

    @Column(name = "plant_id", nullable = false)
    private UUID plantId;

    @Column(name = "plant_address", nullable = false, columnDefinition = "text")
    private String plantAddress;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lots", columnDefinition = "jsonb", nullable = false)
    private List<LogisticsLotItem> lots = new ArrayList<>();

    @Column(name = "assigned_at", nullable = false)
    private OffsetDateTime assignedAt;

    @Column(name = "received_at")
    private OffsetDateTime receivedAt;

    @Column(name = "agent_id", nullable = false)
    private UUID agentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @ColumnDefault("'ASSIGNED'")
    private TransportationStatus status = TransportationStatus.ASSIGNED;

    @Column(name = "remarks", columnDefinition = "text")
    private String remarks;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
