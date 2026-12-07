package com.mpeda.app.sevice;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Read-only lookup against {@code vessel_trip.vessel_profiles} and {@code vessel_trip.trips}
 * to enrich catch lots with vessel, owner, and trip snapshots.
 */
@Slf4j
@Service
public class VesselTripLookupService {

    private static final String QUERY_VESSELS_BY_IDS =
            "SELECT id, vessel_id, owner_id, master_user_id, license_no, snapshot_json " +
            "FROM vessel_profiles WHERE vessel_id IN (:ids)";

    private static final String QUERY_TRIPS_BY_IDS =
            "SELECT id, trip_no, vessel_id, master_user_id, captain_name, departure_port_id, " +
            "departure_at, arrival_at, expected_return_at, status, fishing_area_code " +
            "FROM trips WHERE id IN (:ids)";

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final HikariDataSource ownedDataSource;
    private final ObjectMapper objectMapper;

    @Autowired
    public VesselTripLookupService(
            @Value("${vesseltrip.datasource.url:jdbc:postgresql://10.0.0.221:5432/vessel_trip}") String url,
            @Value("${vesseltrip.datasource.username:postgres}") String username,
            @Value("${vesseltrip.datasource.password:pgadmin}") String password,
            ObjectMapper objectMapper) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("vesseltrip-lookup-pool");
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
        config.setReadOnly(true);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(3000);
        config.setInitializationFailTimeout(-1);
        this.ownedDataSource = new HikariDataSource(config);
        this.jdbcTemplate = new NamedParameterJdbcTemplate(this.ownedDataSource);
        this.objectMapper = objectMapper;
    }

    VesselTripLookupService(NamedParameterJdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.ownedDataSource = null;
        this.objectMapper = objectMapper;
    }

    @PreDestroy
    public void close() {
        if (ownedDataSource != null) {
            ownedDataSource.close();
        }
    }

    public record VesselInfo(Map<String, Object> vesselData, String vesselOwner) {}

    public Map<UUID, VesselInfo> findVesselsByIds(Collection<UUID> vesselIds) {
        Set<UUID> ids = distinctNonNull(vesselIds);
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            Map<UUID, VesselInfo> result = new HashMap<>();
            jdbcTemplate.query(
                    QUERY_VESSELS_BY_IDS,
                    new MapSqlParameterSource("ids", ids),
                    rs -> {
                        UUID vesselId = rs.getObject("vessel_id", UUID.class);
                        if (vesselId == null) {
                            return;
                        }
                        Map<String, Object> data = new LinkedHashMap<>();
                        putIfNotNull(data, "profileId", rs.getObject("id", UUID.class));
                        data.put("vesselId", vesselId);
                        UUID ownerId = rs.getObject("owner_id", UUID.class);
                        putIfNotNull(data, "ownerId", ownerId);
                        putIfNotNull(data, "masterUserId", rs.getObject("master_user_id", UUID.class));
                        putIfNotBlank(data, "licenseNo", rs.getString("license_no"));

                        Map<String, Object> snapshot = parseJsonMap(rs.getString("snapshot_json"));
                        if (!snapshot.isEmpty()) {
                            data.put("snapshot", snapshot);
                        }

                        String owner = extractOwner(snapshot, ownerId);
                        result.put(vesselId, new VesselInfo(data, owner));
                    });
            return result;
        } catch (Exception ex) {
            log.warn("Failed to look up vessel profiles from vessel_trip DB: {}", ex.getMessage());
            return Map.of();
        }
    }

    public Map<UUID, Map<String, Object>> findTripsByIds(Collection<UUID> tripIds) {
        Set<UUID> ids = distinctNonNull(tripIds);
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            Map<UUID, Map<String, Object>> result = new HashMap<>();
            jdbcTemplate.query(
                    QUERY_TRIPS_BY_IDS,
                    new MapSqlParameterSource("ids", ids),
                    rs -> {
                        UUID tripId = rs.getObject("id", UUID.class);
                        if (tripId == null) {
                            return;
                        }
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("tripId", tripId);
                        putIfNotBlank(data, "tripNo", rs.getString("trip_no"));
                        putIfNotNull(data, "vesselId", rs.getObject("vessel_id", UUID.class));
                        putIfNotNull(data, "masterUserId", rs.getObject("master_user_id", UUID.class));
                        putIfNotBlank(data, "captainName", rs.getString("captain_name"));
                        putIfNotNull(data, "departurePortId", rs.getObject("departure_port_id", UUID.class));
                        putTimestamp(data, "departureAt", rs, "departure_at");
                        putTimestamp(data, "arrivalAt", rs, "arrival_at");
                        putTimestamp(data, "expectedReturnAt", rs, "expected_return_at");
                        putIfNotBlank(data, "status", rs.getString("status"));
                        putIfNotBlank(data, "fishingAreaCode", rs.getString("fishing_area_code"));
                        result.put(tripId, data);
                    });
            return result;
        } catch (Exception ex) {
            log.warn("Failed to look up trips from vessel_trip DB: {}", ex.getMessage());
            return Map.of();
        }
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            log.debug("Unable to parse snapshot_json: {}", ex.getMessage());
            return Map.of();
        }
    }

    private static String extractOwner(Map<String, Object> snapshot, UUID ownerId) {
        for (String key : List.of("ownerName", "owner_name", "vesselOwner", "vessel_owner", "owner")) {
            Object val = snapshot.get(key);
            if (val != null && !val.toString().isBlank()) {
                return val.toString().trim();
            }
        }
        return ownerId != null ? ownerId.toString() : null;
    }

    private static Set<UUID> distinctNonNull(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        Set<UUID> set = new LinkedHashSet<>();
        for (UUID id : ids) {
            if (id != null) {
                set.add(id);
            }
        }
        return set;
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value);
        }
    }

    private static void putIfNotBlank(Map<String, Object> map, String key, String value) {
        if (value != null && !value.isBlank()) {
            map.put(key, value);
        }
    }

    private static void putTimestamp(Map<String, Object> map, String key, ResultSet rs, String column)
            throws java.sql.SQLException {
        Timestamp ts = rs.getTimestamp(column);
        if (ts != null) {
            map.put(key, ts.toInstant().atOffset(ZoneOffset.UTC).toString());
        }
    }
}
