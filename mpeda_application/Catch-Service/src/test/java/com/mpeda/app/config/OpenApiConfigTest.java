package com.mpeda.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void catchOpenAPI_defaultsToGatewayServerFirstAndRegistersSchemas() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.catchOpenAPI();

        assertThat(openAPI.getServers()).isNotEmpty();
        assertThat(openAPI.getServers().get(0).getUrl()).isEqualTo("/catch");
        assertThat(openAPI.getServers().get(1).getUrl()).isEqualTo("/");
        assertThat(openAPI.getComponents().getSchemas())
                .containsKeys("MobileRole", "WebRole", "UserStatus", "StakeholderType",
                        "CatchStatus", "LandingStatus", "LotStatus", "ProcurementStatus", "SyncStatus");
    }
}
