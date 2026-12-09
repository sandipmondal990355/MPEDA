package com.mpeda.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.mock.http.client.MockClientHttpRequest;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    private HttpRequest requestWithHeaders(String headerName, String headerValue) {
        MockClientHttpRequest req = new MockClientHttpRequest();
        if (headerName != null) {
            req.getHeaders().add(headerName, headerValue);
        }
        return req;
    }

    @Test
    void catchOpenAPI_registersSchemasAndLeavesServersDynamic() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.catchOpenAPI();

        assertThat(openAPI.getServers()).isNull();
        assertThat(openAPI.getComponents().getSchemas())
                .containsKeys("MobileRole", "WebRole", "UserStatus", "StakeholderType",
                        "CatchStatus", "LandingStatus", "LotStatus", "ProcurementStatus", "SyncStatus");
    }

    @Test
    void resolveServerUrl_directLocalhostRequest_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://localhost:8084/swagger-ui/index.html");
        assertThat(config.resolveServerUrl(req)).isEqualTo("/");
    }

    @Test
    void resolveServerUrl_noHeaders_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();
        assertThat(config.resolveServerUrl(requestWithHeaders(null, null))).isEqualTo("/");
    }

    @Test
    void resolveServerUrl_gatewayReferer_returnsCatchPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://16.4.128.229/catch/swagger-ui/index.html");
        assertThat(config.resolveServerUrl(req)).isEqualTo("/catch");
    }

    @Test
    void resolveServerUrl_forwardedPrefix_returnsNormalizedPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-Prefix", "/catch/");
        assertThat(config.resolveServerUrl(req)).isEqualTo("/catch");
    }

    @Test
    void resolveServerUrl_forwardedForHeader_returnsCatchPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-For", "203.0.113.10");
        assertThat(config.resolveServerUrl(req)).isEqualTo("/catch");
    }
}
