package com.mpeda.app.config;

import com.mpeda.app.enums.HaulStatus;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.TripStatus;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;

import java.net.URI;
import java.util.Arrays;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Vessel-Trip-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";
    private static final String GATEWAY_PREFIX = "/vessel-trip";

    @Value("${openapi.server-url:auto}")
    private String configuredServerUrl = "auto";

    @Bean
    public OpenAPI customOpenAPI() {
        // Leave servers unset so SpringDoc resolves the server base URL per request via ServerBaseUrlCustomizer.
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Seafood Traceability - Vessel-Trip-Service API")
                        .description("REST APIs for managing vessel trips, hauls, GPS trails, offline sync, and today's landings.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("MPEDA Seafood Traceability Tech Team")
                                .email("support@mpeda.gov.in")
                                .url("https://mpeda.gov.in"))
                        .license(new License()
                                .name("Government of India / MPEDA Proprietary")
                                .url("https://mpeda.gov.in")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter JWT Bearer token issued by Identity-Service."))
                        .addSchemas("TripStatus", enumSchema(TripStatus.values(),
                                "Lifecycle statuses for a vessel trip"))
                        .addSchemas("HaulStatus", enumSchema(HaulStatus.values(),
                                "Lifecycle statuses for a fishing haul"))
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.values(),
                                "Stakeholder role types recognized by Vessel-Trip-Service")));
    }

    @Bean
    public ServerBaseUrlCustomizer serverBaseUrlCustomizer() {
        return (serverBaseUrl, httpRequest) -> resolveServerUrl(httpRequest);
    }

    String resolveServerUrl(HttpRequest httpRequest) {
        if (configuredServerUrl != null && !configuredServerUrl.isBlank()
                && !"auto".equalsIgnoreCase(configuredServerUrl.trim())) {
            return configuredServerUrl.trim();
        }
        if (httpRequest == null) {
            return "/";
        }

        HttpHeaders headers = httpRequest.getHeaders();
        String forwardedPrefix = headers.getFirst("X-Forwarded-Prefix");
        if (forwardedPrefix != null && !forwardedPrefix.isBlank()) {
            String normalized = forwardedPrefix.split(",")[0].trim();
            while (normalized.length() > 1 && normalized.endsWith("/")) {
                normalized = normalized.substring(0, normalized.length() - 1);
            }
            return normalized.isEmpty() ? "/" : normalized;
        }

        String referer = headers.getFirst(HttpHeaders.REFERER);
        if (referer != null && !referer.isBlank()) {
            try {
                String path = URI.create(referer.trim()).getPath();
                if (path != null && (path.equals(GATEWAY_PREFIX) || path.startsWith(GATEWAY_PREFIX + "/"))) {
                    return GATEWAY_PREFIX;
                }
                return "/";
            } catch (IllegalArgumentException ignored) {
                // Fall through to proxy-header check
            }
        }

        if (hasHeader(headers, "X-Forwarded-For")
                || hasHeader(headers, "X-Forwarded-Host")
                || hasHeader(headers, "X-Real-IP")) {
            return GATEWAY_PREFIX;
        }

        return "/";
    }

    private static boolean hasHeader(HttpHeaders headers, String name) {
        String value = headers.getFirst(name);
        return value != null && !value.isBlank();
    }

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return new StringSchema()
                ._enum(Arrays.stream(values).map(Enum::name).toList())
                .description(description);
    }
}
