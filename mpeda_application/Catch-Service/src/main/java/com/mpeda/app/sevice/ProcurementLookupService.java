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

    private static final String QUERY_VESSEL_BY_ID =
            "SELECT id, registration_no, name, imo_no, owner_id, flag_country, license_no, " +
            "call_sign, home_port, size, address, status FROM vessels WHERE id = :id";

    private static final String QUERY_TRIP_BY_ID =
            "SELECT id, trip_no, vessel_id, master_user_id, captain_name, departure_port_id, " +
            "departure_at, arrival_at, expected_return_at, status, fishing_area_code " +
            "FROM trips WHERE id = :id";

    private static final String QUERY_USERS_BY_IDS =
            "SELECT id, user_id, first_name, middle_name, last_name, mobile_number, email, " +
            "registration_number, organization_details, home_port, status " +
            "FROM users WHERE id IN (:ids)";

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
        if (vesselId == null || masterdataJdbc == null) {
            return Map.of();
        }
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            masterdataJdbc.query(QUERY_VESSEL_BY_ID, new MapSqlParameterSource("id", vesselId), rs -> {
                data.put("vesselId", rs.getObject("id", UUID.class));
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
            });
            return data;
        } catch (Exception ex) {
            log.warn("Failed to look up vessel {} from masterdata_db: {}", vesselId, ex.getMessage());
            return Map.of();
        }
    }

    public Map<String, Object> findTripById(UUID tripId) {
        if (tripId == null || vesseltripJdbc == null) {
            return Map.of();
        }
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            vesseltripJdbc.query(QUERY_TRIP_BY_ID, new MapSqlParameterSource("id", tripId), rs -> {
                data.put("tripId", rs.getObject("id", UUID.class));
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
            });
            return data;
        } catch (Exception ex) {
            log.warn("Failed to look up trip {} from vessel_trip DB: {}", tripId, ex.getMessage());
            return Map.of();
        }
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
                users.put(id, data);
            });
            return users;
        } catch (Exception ex) {
            log.warn("Failed to look up users from Identity-Service DB: {}", ex.getMessage());
            return Map.of();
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
