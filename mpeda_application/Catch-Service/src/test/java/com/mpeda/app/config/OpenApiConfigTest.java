package com.mpeda.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void catchOpenAPI_defaultsToDirectServerFirstAndRegistersSchemas() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.catchOpenAPI();

        assertThat(openAPI.getServers()).isNotEmpty();
        assertThat(openAPI.getServers().get(0).getUrl()).isEqualTo("/");
        assertThat(openAPI.getServers().get(1).getUrl()).isEqualTo("/catch");
        assertThat(openAPI.getComponents().getSchemas())
                .containsKeys("MobileRole", "WebRole", "UserStatus", "StakeholderType",
                        "CatchStatus", "LandingStatus", "LotStatus", "ProcurementStatus", "SyncStatus");
    }
}
