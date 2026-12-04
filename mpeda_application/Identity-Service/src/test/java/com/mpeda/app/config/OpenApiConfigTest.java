package com.mpeda.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.mock.http.client.MockClientHttpRequest;

import static org.junit.jupiter.api.Assertions.*;

class OpenApiConfigTest {

    private HttpRequest requestWithHeaders(String headerName, String headerValue) {
        MockClientHttpRequest req = new MockClientHttpRequest();
        if (headerName != null) {
            req.getHeaders().add(headerName, headerValue);
        }
        return req;
    }

    @Test
    void resolveServerUrl_directLocalhostRequest_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://localhost:8081/swagger-ui/index.html");
        assertEquals("/", config.resolveServerUrl(req));
    }

    @Test
    void resolveServerUrl_gatewayReferer_returnsIdentityPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders(HttpHeaders.REFERER, "http://16.4.128.229/identity/swagger-ui/index.html");
        assertEquals("/identity", config.resolveServerUrl(req));
    }

    @Test
    void resolveServerUrl_forwardedPrefix_returnsNormalizedPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-Prefix", "/identity/");
        assertEquals("/identity", config.resolveServerUrl(req));
    }

    @Test
    void resolveServerUrl_forwardedForHeader_returnsIdentityPrefix() {
        OpenApiConfig config = new OpenApiConfig();
        HttpRequest req = requestWithHeaders("X-Forwarded-For", "203.0.113.10");
        assertEquals("/identity", config.resolveServerUrl(req));
    }

    @Test
    void resolveServerUrl_noHeaders_returnsRootSlash() {
        OpenApiConfig config = new OpenApiConfig();
        assertEquals("/", config.resolveServerUrl(requestWithHeaders(null, null)));
    }

    @Test
    void publicEndpointsSecurityCustomizer_clearsSecurityOnLoginOnly() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.customOpenAPI();

        Operation loginOp = new Operation().operationId("login");
        Operation meOp = new Operation().operationId("getCurrentUserProfile");
        openAPI.setPaths(new Paths()
                .addPathItem("/api/v1/auth/login", new PathItem().post(loginOp))
                .addPathItem("/api/v1/auth/me", new PathItem().get(meOp)));

        config.publicEndpointsSecurityCustomizer().customise(openAPI);

        assertNotNull(loginOp.getSecurity());
        assertTrue(loginOp.getSecurity().isEmpty());
        assertNull(meOp.getSecurity());
    }
}
