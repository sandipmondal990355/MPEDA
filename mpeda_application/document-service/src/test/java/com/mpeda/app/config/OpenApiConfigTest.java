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
    void customOpenAPI_leavesServersUnsetForDynamicResolution() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.customOpenAPI();

        assertThat(openAPI.getServers()).isNullOrEmpty();
        assertThat(openAPI.getComponents().getSchemas())
                .containsKeys("ResourceType", "DocumentCategory", "DocumentStatus");
    }

    @Test
    void resolveServerUrl_directLocalhostRequest_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://localhost:8085/swagger-ui/index.html");

        assertThat(config.resolveServerUrl(req)).isEqualTo("/");
    }

    @Test
    void resolveServerUrl_gatewayReferer_returnsDocumentPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://16.4.128.229/document/swagger-ui/index.html");

        assertThat(config.resolveServerUrl(req)).isEqualTo("/document");
    }

    @Test
    void resolveServerUrl_forwardedPrefix_returnsNormalizedPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-Prefix", "/document/");

        assertThat(config.resolveServerUrl(req)).isEqualTo("/document");
    }

    @Test
    void resolveServerUrl_forwardedForHeader_returnsDocumentPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-For", "203.0.113.10");

        assertThat(config.resolveServerUrl(req)).isEqualTo("/document");
    }

    @Test
    void resolveServerUrl_noHeaders_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();

        assertThat(config.resolveServerUrl(requestWithHeaders(null, null))).isEqualTo("/");
    }
}
