package com.mpeda.app.config;

import com.mpeda.app.enums.AppLanguage;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.TokenStatus;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Identity-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";
    private static final String GATEWAY_PREFIX = "/identity";

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/languages",
            "/api/v1/auth/mobile-roles",
            "/api/v1/auth/register",
            "/api/v1/auth/set-mpin",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh-token",
            "/api/v1/auth/reset-mpin",
            "/api/v1/web/auth/login",
            "/api/v1/web/auth/refresh-token",
            "/api/v1/web/auth/forgot-password",
            "/api/v1/web/auth/reset-password"
    );

    @Value("${openapi.server-url:auto}")
    private String configuredServerUrl = "auto";

    @Bean
    public OpenAPI customOpenAPI() {
        // Leave servers unset so SpringDoc resolves the server base URL per request via ServerBaseUrlCustomizer.
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Seafood Traceability - Identity-Service API")
                        .version("1.0.0")
                        .description("REST API for MPEDA Identity & Access Management Service, Multi-stakeholder Registration, Authentication and RBAC.\n\n" +
                                "### Role-Based Access Control (RBAC)\n\n" +
                                "| Category | Enum | Values |\n" +
                                "| --- | --- | --- |\n" +
                                "| Mobile Roles | MobileRole | VESSEL_OPERATOR, CAPTAIN, AGENT, PROCESSING_UNIT, EXPORTER |\n" +
                                "| Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR, EXPORTER |\n" +
                                "| User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |\n" +
                                "| App Languages | AppLanguage | ENGLISH, HINDI, TELUGU, TAMIL, MALAYALAM, BENGALI, GUJARATI, MARATHI, ODIA, KANNADA |\n" +
                                "| Token Statuses | TokenStatus | VERIFIED, CONSUMED, EXPIRED |")
                        .contact(new Contact()
                                .name("MPEDA Support")
                                .email("support@mpeda.gov.in")
                                .url("https://mpeda.gov.in"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter JWT Bearer token issued by Identity-Service (MobileRole or WebRole token)."))
                        .addSchemas("MobileRole", enumSchema(MobileRole.values(),
                                "Roles assigned to mobile application users"))
                        .addSchemas("WebRole", enumSchema(WebRole.values(),
                                "Roles assigned to web portal users"))
                        .addSchemas("UserStatus", enumSchema(UserStatus.values(),
                                "Account lifecycle statuses for users"))
                        .addSchemas("AppLanguage", enumSchema(AppLanguage.values(),
                                "Supported application languages for user preferences"))
                        .addSchemas("TokenStatus", enumSchema(TokenStatus.values(),
                                "Verification token lifecycle statuses (VERIFIED, CONSUMED, EXPIRED)")));
    }

    @Bean
    public OpenApiCustomizer publicEndpointsSecurityCustomizer() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, pathItem) -> {
                if (isPublicPath(path) && pathItem != null) {
                    // Override global BearerAuth requirement so Swagger UI does not lock public endpoints
                    pathItem.readOperations().forEach(operation ->
                            operation.setSecurity(Collections.emptyList()));
                }
            });
        };
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.contains(path)
                || path.startsWith("/api/v1/auth/mobile-otp/")
                || path.startsWith("/api/v1/auth/email-otp/");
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
