package com.mpeda.app.sevice;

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
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Read-only lookups against {@code masterdata_db.vessels}, {@code vessel_trip.trips},
 * and {@code Identity-Service.users} to enrich lot summaries with human-readable details.
 */
@Slf4j
@Service
public class ProcurementLookupService {

    private static final String QUERY_VESSELS_BY_IDS =
            "SELECT id, registration_no, name, imo_no, owner_id, flag_country, license_no, " +
            "call_sign, home_port, size, address, status FROM vessels WHERE id IN (:ids)";

    private static final String QUERY_TRIPS_BY_IDS =
            "SELECT id, trip_no, vessel_id, master_user_id, captain_name, departure_port_id, " +
            "departure_at, arrival_at, expected_return_at, status, fishing_area_code " +
            "FROM trips WHERE id IN (:ids)";

    private static final String QUERY_USERS_BY_IDS =
            "SELECT u.id, u.user_id, u.first_name, u.middle_name, u.last_name, u.mobile_number, u.email, " +
            "u.registration_number, u.organization_details, u.home_port, u.status, r.name AS role_name " +
            "FROM users u " +
            "LEFT JOIN user_roles ur ON ur.user_id = u.user_id AND ur.is_active = true " +
            "LEFT JOIN roles r ON r.id = ur.role_id AND r.is_active = true " +
            "WHERE u.id IN (:ids) " +
            "ORDER BY ur.assigned_at ASC NULLS LAST";

    private static final String QUERY_SPECIES_BY_IDS =
            "SELECT id, faocode, common_name, scientific_name, active FROM species WHERE id IN (:ids)";

    private static final String QUERY_HARBOUR_BY_ID =
            "SELECT id, code, name, state, country FROM harbours WHERE id = :id";

    private final NamedParameterJdbcTemplate masterdataJdbc;
    private final NamedParameterJdbcTemplate vesseltripJdbc;
    private final NamedParameterJdbcTemplate identityJdbc;
    private final HikariDataSource masterdataPool;
    private final HikariDataSource vesseltripPool;
    private final HikariDataSource identityPool;

    @Autowired
    public ProcurementLookupService(
            @Value("${masterdata.datasource.url:jdbc:postgresql://10.0.0.221:5432/masterdata_db}") String masterUrl,
            @Value("${masterdata.datasource.username:postgres}") String masterUser,
            @Value("${masterdata.datasource.password:pgadmin}") String masterPass,
            @Value("${vesseltrip.datasource.url:jdbc:postgresql://10.0.0.221:5432/vessel_trip}") String tripUrl,
            @Value("${vesseltrip.datasource.username:postgres}") String tripUser,
            @Value("${vesseltrip.datasource.password:pgadmin}") String tripPass,
            @Value("${identity.datasource.url:jdbc:postgresql://10.0.0.221:5432/Identity-Service}") String idUrl,
            @Value("${identity.datasource.username:postgres}") String idUser,
            @Value("${identity.datasource.password:pgadmin}") String idPass) {
        this.masterdataPool = buildPool("procurement-masterdata-pool", masterUrl, masterUser, masterPass);
        this.masterdataJdbc = new NamedParameterJdbcTemplate(this.masterdataPool);
        this.vesseltripPool = buildPool("procurement-vesseltrip-pool", tripUrl, tripUser, tripPass);
        this.vesseltripJdbc = new NamedParameterJdbcTemplate(this.vesseltripPool);
        this.identityPool = buildPool("procurement-identity-pool", idUrl, idUser, idPass);
        this.identityJdbc = new NamedParameterJdbcTemplate(this.identityPool);
    }

    ProcurementLookupService(NamedParameterJdbcTemplate masterdataJdbc,
                             NamedParameterJdbcTemplate vesseltripJdbc,
                             NamedParameterJdbcTemplate identityJdbc) {
        this.masterdataJdbc = masterdataJdbc;
        this.vesseltripJdbc = vesseltripJdbc;
        this.identityJdbc = identityJdbc;
        this.masterdataPool = null;
        this.vesseltripPool = null;
        this.identityPool = null;
    }

    private static HikariDataSource buildPool(String poolName, String url, String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(poolName);
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("org.postgresql.Driver");
        config.setReadOnly(true);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(3000);
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }

    @PreDestroy
    public void close() {
        if (masterdataPool != null) masterdataPool.close();
        if (vesseltripPool != null) vesseltripPool.close();
        if (identityPool != null) identityPool.close();
    }

    public Map<String, Object> findVesselById(UUID vesselId) {
        if (vesselId == null) return Map.of();
        return findVesselsByIds(List.of(vesselId)).getOrDefault(vesselId, Map.of());
    }

    public Map<UUID, Map<String, Object>> findVesselsByIds(Collection<UUID> vesselIds) {
        Set<UUID> ids = distinctNonNull(vesselIds);
        if (ids.isEmpty() || masterdataJdbc == null) {
            return Map.of();
        }
        try {
            Map<UUID, Map<String, Object>> vessels = new HashMap<>();
            masterdataJdbc.query(QUERY_VESSELS_BY_IDS, new MapSqlParameterSource("ids", ids), rs -> {
                UUID id = rs.getObject("id", UUID.class);
                if (id == null) return;
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("vesselId", id);
                putIfNotBlank(data, "registrationNo", rs.getString("registration_no"));
                putIfNotBlank(data, "name", rs.getString("name"));
                putIfNotBlank(data, "imoNo", rs.getString("imo_no"));
                putIfNotNull(data, "ownerId", rs.getObject("owner_id", UUID.class));
                putIfNotBlank(data, "flagCountry", rs.getString("flag_country"));
                putIfNotBlank(data, "licenseNo", rs.getString("license_no"));
                putIfNotBlank(data, "callSign", rs.getString("call_sign"));
                putIfNotNull(data, "homePort", rs.getObject("home_port", UUID.class));
                putIfNotBlank(data, "size", rs.getString("size"));
                putIfNotBlank(data, "address", rs.getString("address"));
                putIfNotBlank(data, "status", rs.getString("status"));
                vessels.put(id, data);
            });
            Set<UUID> ownerIds = new LinkedHashSet<>();
            for (Map<String, Object> data : vessels.values()) {
                Object homePortObj = data.get("homePort");
                if (homePortObj instanceof UUID homePortId) {
                    Map<String, Object> harbour = findHarbourById(homePortId);
                    if (!harbour.isEmpty()) {
                        putIfNotBlank(data, "homePortName", (String) harbour.get("name"));
                        putIfNotBlank(data, "homePortCode", (String) harbour.get("code"));
                        putIfNotBlank(data, "homePortState", (String) harbour.get("state"));
                    }
                }
                if (data.get("ownerId") instanceof UUID ownerId) {
                    ownerIds.add(ownerId);
                }
            }
            if (!ownerIds.isEmpty()) {
                Map<UUID, Map<String, Object>> owners = findUsersByIds(ownerIds);
                for (Map<String, Object> data : vessels.values()) {
                    if (data.get("ownerId") instanceof UUID ownerId) {
                        Map<String, Object> owner = owners.get(ownerId);
                        if (owner != null && !owner.isEmpty()) {
                            putIfNotBlank(data, "ownerName", (String) owner.get("fullName"));
                            data.put("owner", owner);
                        }
                    }
                }
            }
            return vessels;
        } catch (Exception ex) {
            log.warn("Failed to look up vessels from masterdata_db: {}", ex.getMessage());
            return Map.of();
        }
    }

    public Map<String, Object> findTripById(UUID tripId) {
        if (tripId == null) return Map.of();
        return findTripsByIds(List.of(tripId)).getOrDefault(tripId, Map.of());
    }

    public Map<UUID, Map<String, Object>> findTripsByIds(Collection<UUID> tripIds) {
        Set<UUID> ids = distinctNonNull(tripIds);
        if (ids.isEmpty() || vesseltripJdbc == null) {
            return Map.of();
        }
        try {
            Map<UUID, Map<String, Object>> trips = new HashMap<>();
            vesseltripJdbc.query(QUERY_TRIPS_BY_IDS, new MapSqlParameterSource("ids", ids), rs -> {
                UUID id = rs.getObject("id", UUID.class);
                if (id == null) return;
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("tripId", id);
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
                trips.put(id, data);
            });
            for (Map<String, Object> data : trips.values()) {
                Object depPortObj = data.get("departurePortId");
                if (depPortObj instanceof UUID depPortId) {
                    Map<String, Object> harbour = findHarbourById(depPortId);
                    if (!harbour.isEmpty()) {
                        putIfNotBlank(data, "departurePortName", (String) harbour.get("name"));
                        putIfNotBlank(data, "departurePortCode", (String) harbour.get("code"));
                        putIfNotBlank(data, "departurePortState", (String) harbour.get("state"));
                    }
                }
            }
            return trips;
        } catch (Exception ex) {
            log.warn("Failed to look up trips from vessel_trip DB: {}", ex.getMessage());
            return Map.of();
        }
    }

    private static Set<UUID> distinctNonNull(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        Set<UUID> set = new LinkedHashSet<>();
        for (UUID id : ids) {
            if (id != null) set.add(id);
        }
        return set;
    }

    public Map<UUID, Map<String, Object>> findUsersByIds(Collection<UUID> userIds) {
        if (userIds == null || userIds.isEmpty() || identityJdbc == null) {
            return Map.of();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : userIds) {
            if (id != null) ids.add(id);
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            Map<UUID, Map<String, Object>> users = new HashMap<>();
            identityJdbc.query(QUERY_USERS_BY_IDS, new MapSqlParameterSource("ids", ids), rs -> {
                UUID id = rs.getObject("id", UUID.class);
                if (id == null) return;
                String roleName = rs.getString("role_name");
                Map<String, Object> existing = users.get(id);
                if (existing != null) {
                    if (roleName != null && !roleName.isBlank()) {
                        @SuppressWarnings("unchecked")
                        List<String> roleList = (List<String>) existing.computeIfAbsent("roles", k -> new ArrayList<String>());
                        String trimmedRole = roleName.trim();
                        if (!roleList.contains(trimmedRole)) {
                            roleList.add(trimmedRole);
                        }
                        existing.putIfAbsent("role", trimmedRole);
                    }
                    return;
                }
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("id", id);
                putIfNotBlank(data, "userId", rs.getString("user_id"));
                String first = rs.getString("first_name");
                String middle = rs.getString("middle_name");
                String last = rs.getString("last_name");
                putIfNotBlank(data, "firstName", first);
                putIfNotBlank(data, "middleName", middle);
                putIfNotBlank(data, "lastName", last);
                String fullName = buildFullName(first, middle, last);
                putIfNotBlank(data, "fullName", fullName);
                putIfNotBlank(data, "mobileNumber", rs.getString("mobile_number"));
                putIfNotBlank(data, "email", rs.getString("email"));
                putIfNotBlank(data, "registrationNumber", rs.getString("registration_number"));
                putIfNotBlank(data, "organizationDetails", rs.getString("organization_details"));
                putIfNotBlank(data, "homePort", rs.getString("home_port"));
                putIfNotBlank(data, "status", rs.getString("status"));
                List<String> roleList = new ArrayList<>();
                if (roleName != null && !roleName.isBlank()) {
                    String trimmedRole = roleName.trim();
                    roleList.add(trimmedRole);
                    data.put("role", trimmedRole);
                }
                data.put("roles", roleList);
                users.put(id, data);
            });
            return users;
        } catch (Exception ex) {
            log.warn("Failed to look up users from Identity-Service DB: {}", ex.getMessage());
            return Map.of();
        }
    }

    public Map<UUID, Map<String, Object>> findSpeciesByIds(Collection<UUID> speciesIds) {
        if (speciesIds == null || speciesIds.isEmpty() || masterdataJdbc == null) {
            return Map.of();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : speciesIds) {
            if (id != null) ids.add(id);
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            Map<UUID, Map<String, Object>> speciesMap = new HashMap<>();
            masterdataJdbc.query(QUERY_SPECIES_BY_IDS, new MapSqlParameterSource("ids", ids), rs -> {
                UUID id = rs.getObject("id", UUID.class);
                if (id == null) return;
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("speciesId", id);
                putIfNotBlank(data, "faoCode", rs.getString("faocode"));
                String commonName = rs.getString("common_name");
                String scientificName = rs.getString("scientific_name");
                putIfNotBlank(data, "commonName", commonName);
                putIfNotBlank(data, "scientificName", scientificName);
                String displayName = (commonName != null && !commonName.isBlank()) ? commonName.trim() : scientificName;
                putIfNotBlank(data, "speciesName", displayName);
                data.put("active", rs.getBoolean("active"));
                speciesMap.put(id, data);
            });
            return speciesMap;
        } catch (Exception ex) {
            log.warn("Failed to look up species details from masterdata_db: {}", ex.getMessage());
            return Map.of();
        }
    }

    public Map<String, Object> findHarbourById(UUID harbourId) {
        if (harbourId == null || masterdataJdbc == null) {
            return Map.of();
        }
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            masterdataJdbc.query(QUERY_HARBOUR_BY_ID, new MapSqlParameterSource("id", harbourId), rs -> {
                data.put("harbourId", rs.getObject("id", UUID.class));
                putIfNotBlank(data, "code", rs.getString("code"));
                putIfNotBlank(data, "name", rs.getString("name"));
                putIfNotBlank(data, "state", rs.getString("state"));
                putIfNotBlank(data, "country", rs.getString("country"));
            });
            return data;
        } catch (Exception ex) {
            log.warn("Failed to look up harbour {} from masterdata_db: {}", harbourId, ex.getMessage());
            return Map.of();
        }
    }

    /**
     * Checks whether the given exporter UUID and agent UUID have an active (non-deleted) mapping
     * in {@code Identity-Service.exporter_agents}.
     */
    public boolean isExporterLinkedToAgent(UUID exporterId, UUID agentId) {
        if (exporterId == null || agentId == null || identityJdbc == null) {
            return false;
        }
        String sql = """
                SELECT COUNT(*)
                FROM exporter_agents ea
                JOIN users e ON e.user_id = ea.exporter_user_id
                JOIN users a ON a.user_id = ea.agent_user_id
                WHERE e.id = :exporterId
                  AND a.id = :agentId
                  AND COALESCE(ea.is_deleted, FALSE) = FALSE
                """;
        try {
            Integer count = identityJdbc.queryForObject(
                    sql,
                    new MapSqlParameterSource()
                            .addValue("exporterId", exporterId)
                            .addValue("agentId", agentId),
                    Integer.class
            );
            return count != null && count > 0;
        } catch (Exception ex) {
            log.warn("Failed to verify exporter-agent link ({}, {}) in Identity-Service DB: {}",
                    exporterId, agentId, ex.getMessage());
            return false;
        }
    }

    /**
     * Fetches all active (non-deleted) agent UUIDs mapped under the given exporter UUID
     * in {@code Identity-Service.exporter_agents}.
     */
    public List<UUID> findAgentIdsByExporterId(UUID exporterId) {
        if (exporterId == null || identityJdbc == null) {
            return List.of();
        }
        String sql = """
                SELECT DISTINCT a.id
                FROM exporter_agents ea
                JOIN users e ON e.user_id = ea.exporter_user_id
                JOIN users a ON a.user_id = ea.agent_user_id
                WHERE e.id = :exporterId
                  AND COALESCE(ea.is_deleted, FALSE) = FALSE
                """;
        try {
            return identityJdbc.query(
                    sql,
                    new MapSqlParameterSource("exporterId", exporterId),
                    (rs, rowNum) -> rs.getObject("id", UUID.class)
            );
        } catch (Exception ex) {
            log.warn("Failed to look up agent IDs for exporter {} in Identity-Service DB: {}",
                    exporterId, ex.getMessage());
            return List.of();
        }
    }

    private static String buildFullName(String first, String middle, String last) {
        StringBuilder sb = new StringBuilder();
        for (String part : List.of(
                first != null ? first.trim() : "",
                middle != null ? middle.trim() : "",
                last != null ? last.trim() : "")) {
            if (!part.isEmpty()) {
                if (!sb.isEmpty()) sb.append(' ');
                sb.append(part);
            }
        }
        return sb.toString();
    }

    private static void putIfNotNull(Map<String, Object> map, String key, Object value) {
        if (value != null) map.put(key, value);
    }

    private static void putIfNotBlank(Map<String, Object> map, String key, String value) {
        if (value != null && !value.isBlank()) map.put(key, value);
    }

    private static void putTimestamp(Map<String, Object> map, String key, ResultSet rs, String column)
            throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        if (ts != null) {
            map.put(key, ts.toInstant().atOffset(ZoneOffset.UTC).toString());
        }
    }
}
