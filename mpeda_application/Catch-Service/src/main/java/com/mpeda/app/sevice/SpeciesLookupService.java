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

import java.util.*;

/**
 * Read-only lookup against {@code masterdata_db.species} to resolve species names by ID.
 */
@Slf4j
@Service
public class SpeciesLookupService {

    private static final String QUERY_SPECIES_BY_IDS =
            "SELECT id, common_name, scientific_name FROM species WHERE id IN (:ids)";

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final HikariDataSource ownedDataSource;

    @Autowired
    public SpeciesLookupService(
            @Value("${masterdata.datasource.url:jdbc:postgresql://10.0.0.221:5432/masterdata_db}") String url,
            @Value("${masterdata.datasource.username:postgres}") String username,
            @Value("${masterdata.datasource.password:pgadmin}") String password) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("masterdata-species-pool");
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

    SpeciesLookupService(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.ownedDataSource = null;
    }

    @PreDestroy
    public void close() {
        if (ownedDataSource != null) {
            ownedDataSource.close();
        }
    }

    /** Returns a map of speciesId to species name (common_name, falling back to scientific_name). */
    public Map<UUID, String> findSpeciesNamesByIds(Collection<UUID> speciesIds) {
        if (speciesIds == null || speciesIds.isEmpty()) {
            return Map.of();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (UUID id : speciesIds) {
            if (id != null) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return Map.of();
        }

        try {
            Map<UUID, String> names = new HashMap<>();
            jdbcTemplate.query(
                    QUERY_SPECIES_BY_IDS,
                    new MapSqlParameterSource("ids", ids),
                    rs -> {
                        UUID id = rs.getObject("id", UUID.class);
                        String name = firstNonBlank(
                                rs.getString("common_name"),
                                rs.getString("scientific_name"));
                        if (id != null && name != null) {
                            names.put(id, name);
                        }
                    });
            return names;
        } catch (Exception ex) {
            log.warn("Failed to look up species names from masterdata_db.species: {}", ex.getMessage());
            return Map.of();
        }
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }
}
