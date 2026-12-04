package com.mpeda.app.service.impl;

import com.mpeda.app.dto.response.HarbourDetailsDto;
import com.mpeda.app.dto.response.UserResponseDto;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Read-only lookup against {@code masterdata_db.harbours} to resolve user home port details.
 */
@Slf4j
@Service
public class HarbourLookupService {

    private static final String SELECT_COLUMNS =
            "SELECT id, code, name, state, country, latitude, longitude, active FROM harbours ";

    private static final String QUERY_HARBOURS_BY_IDS =
            SELECT_COLUMNS + "WHERE id IN (:ids)";

    private static final String QUERY_HARBOUR_BY_CODE_OR_NAME =
            SELECT_COLUMNS + "WHERE LOWER(code) = LOWER(:identifier) OR LOWER(name) = LOWER(:identifier) LIMIT 1";

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final HikariDataSource ownedDataSource;

    @Autowired
    public HarbourLookupService(
            @Value("${masterdata.datasource.url:jdbc:postgresql://10.0.0.221:5432/masterdata_db}") String url,
            @Value("${masterdata.datasource.username:postgres}") String username,
            @Value("${masterdata.datasource.password:pgadmin}") String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("masterdata-harbour-pool");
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
    }

    HarbourLookupService(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.ownedDataSource = null;
    }

    @PreDestroy
    public void close() {
        if (ownedDataSource != null) {
            ownedDataSource.close();
        }
    }

    /** Resolves a single homePort identifier (UUID, or fallback code/name) from {@code harbours}. */
    public HarbourDetailsDto findByHomePort(String homePort) {
        if (homePort == null || homePort.isBlank()) {
            return null;
        }
        String trimmed = homePort.trim();
        return findByHomePorts(List.of(trimmed)).get(trimmed);
    }

    /** Batch-resolves distinct homePort values, keyed by the trimmed homePort string. */
    public Map<String, HarbourDetailsDto> findByHomePorts(Collection<String> homePorts) {
        if (homePorts == null || homePorts.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Set<String>> uuidToKeys = new LinkedHashMap<>();
        Set<String> nonUuidKeys = new LinkedHashSet<>();

        for (String raw : homePorts) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String trimmed = raw.trim();
            UUID parsed = tryParseUuid(trimmed);
            if (parsed != null) {
                uuidToKeys.computeIfAbsent(parsed, ignored -> new LinkedHashSet<>()).add(trimmed);
            } else {
                nonUuidKeys.add(trimmed);
            }
        }

        Map<String, HarbourDetailsDto> result = new HashMap<>();

        if (!uuidToKeys.isEmpty()) {
            try {
                jdbcTemplate.query(
                        QUERY_HARBOURS_BY_IDS,
                        new MapSqlParameterSource("ids", uuidToKeys.keySet()),
                        rs -> {
                            HarbourDetailsDto dto = mapRow(rs);
                            if (dto.id() != null) {
                                Set<String> keys = uuidToKeys.get(dto.id());
                                if (keys != null) {
                                    for (String key : keys) {
                                        result.put(key, dto);
                                    }
                                }
                            }
                        });
            } catch (Exception ex) {
                log.warn("Failed to look up harbours by ID from masterdata_db.harbours: {}", ex.getMessage());
            }
        }

        for (String identifier : nonUuidKeys) {
            try {
                List<HarbourDetailsDto> matches = jdbcTemplate.query(
                        QUERY_HARBOUR_BY_CODE_OR_NAME,
                        new MapSqlParameterSource("identifier", identifier),
                        (rs, rowNum) -> mapRow(rs));
                if (!matches.isEmpty()) {
                    result.put(identifier, matches.get(0));
                }
            } catch (Exception ex) {
                log.warn("Failed to look up harbour '{}' from masterdata_db.harbours: {}", identifier, ex.getMessage());
            }
        }

        return result;
    }

    /** Enriches a single {@link UserResponseDto} with {@code homePortDetails} when available. */
    public static UserResponseDto enrich(UserResponseDto dto, HarbourLookupService lookupService) {
        if (dto == null || lookupService == null || dto.homePort() == null || dto.homePort().isBlank()) {
            return dto;
        }
        HarbourDetailsDto details = lookupService.findByHomePort(dto.homePort());
        return details != null ? applyHomePortDetails(dto, details) : dto;
    }

    /** Batch-enriches a list of {@link UserResponseDto}s with {@code homePortDetails}. */
    public static List<UserResponseDto> enrichAll(List<UserResponseDto> dtos, HarbourLookupService lookupService) {
        if (dtos == null || dtos.isEmpty() || lookupService == null) {
            return dtos;
        }
        Set<String> homePorts = new LinkedHashSet<>();
        for (UserResponseDto dto : dtos) {
            if (dto != null && dto.homePort() != null && !dto.homePort().isBlank()) {
                homePorts.add(dto.homePort().trim());
            }
        }
        if (homePorts.isEmpty()) {
            return dtos;
        }
        Map<String, HarbourDetailsDto> resolved = lookupService.findByHomePorts(homePorts);
        if (resolved == null || resolved.isEmpty()) {
            return dtos;
        }
        return dtos.stream()
                .map(dto -> {
                    if (dto == null || dto.homePort() == null || dto.homePort().isBlank()) {
                        return dto;
                    }
                    HarbourDetailsDto details = resolved.get(dto.homePort().trim());
                    return details != null ? applyHomePortDetails(dto, details) : dto;
                })
                .toList();
    }

    /** Batch-enriches a {@link Page} of {@link UserResponseDto}s with {@code homePortDetails}. */
    public static Page<UserResponseDto> enrichPage(Page<UserResponseDto> page, HarbourLookupService lookupService) {
        if (page == null || page.isEmpty() || lookupService == null) {
            return page;
        }
        List<UserResponseDto> content = page.getContent();
        List<UserResponseDto> enriched = enrichAll(content, lookupService);
        Map<UUID, UserResponseDto> byId = new HashMap<>(enriched.size());
        for (UserResponseDto dto : enriched) {
            if (dto != null && dto.id() != null) {
                byId.put(dto.id(), dto);
            }
        }
        return page.map(dto -> dto != null && dto.id() != null ? byId.getOrDefault(dto.id(), dto) : dto);
    }

    private static UserResponseDto applyHomePortDetails(UserResponseDto dto, HarbourDetailsDto details) {
        return new UserResponseDto(
                dto.id(),
                dto.userId(),
                dto.firstName(),
                dto.middleName(),
                dto.lastName(),
                dto.fullName(),
                dto.email(),
                dto.emailVerified(),
                dto.mobileNumber(),
                dto.mobileVerified(),
                dto.roles(),
                dto.registrationNumber(),
                dto.homePort(),
                details,
                dto.address(),
                dto.organizationDetails(),
                dto.status(),
                dto.language(),
                dto.registrationStatus(),
                dto.createdAt(),
                dto.updatedAt()
        );
    }

    private static HarbourDetailsDto mapRow(ResultSet rs) throws SQLException {
        return new HarbourDetailsDto(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("state"),
                rs.getString("country"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                rs.getObject("active", Boolean.class)
        );
    }

    private static UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
