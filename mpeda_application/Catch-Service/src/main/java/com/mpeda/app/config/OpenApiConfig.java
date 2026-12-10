package com.mpeda.app.config;

import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.enums.LotStatus;
import com.mpeda.app.enums.ProcurementStatus;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.SyncStatus;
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
import java.util.List;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Catch-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    private static final String GATEWAY_PREFIX = "/catch";

    @Value("${openapi.server-url:auto}")
    private String configuredServerUrl = "auto";

    @Bean
    public OpenAPI catchOpenAPI() {
        // Leave servers unset so SpringDoc resolves "/" locally and "/catch" behind Nginx via ServerBaseUrlCustomizer.
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Seafood Traceability - Catch-Service API")
                        .description("Enterprise REST APIs for managing MPEDA Catch Recording, Landings, Commercial Lots, " +
                                "Offline Sync, Traceability, and Catch Procurement Variance.\n\n" +
                                "### Role-Based Access Control (RBAC)\n\n" +
                                "| Category | Enum | Values |\n" +
                                "| --- | --- | --- |\n" +
                                "| Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |\n" +
                                "| Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |\n" +
                                "| User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |\n" +
                                "| Stakeholder Roles | StakeholderType | VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER |\n" +
                                "| Catch Status | CatchStatus | DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED |\n" +
                                "| Landing Status | LandingStatus | OPEN, CLOSED, REJECTED |\n" +
                                "| Lot Status | LotStatus | CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED |\n" +
                                "| Procurement Status | ProcurementStatus | RESERVED, *_RESERVED (e.g., AGENT_RESERVED), PENDING_APPROVAL, *_PENDING_APPROVAL (e.g., VESSEL_OWNER_PENDING_APPROVAL), CONFIRMED, *_CONFIRMED (e.g., AGENT_CONFIRMED), CANCELLED |\n" +
                                "| Sync Status | SyncStatus | APPLIED, DUPLICATE, REJECTED |")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("MPEDA Support")
                                .email("support@mpeda.gov.in")
                                .url("https://mpeda.gov.in"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter JWT Bearer token issued by Identity-Service (MobileRole or WebRole token)."))
                        .addSchemas("MobileRole", enumSchema(
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT"),
                                "Roles assigned to mobile application users"))
                        .addSchemas("WebRole", enumSchema(
                                List.of("SUPER_ADMIN", "MPEDA_OFFICER", "OPERATOR"),
                                "Roles assigned to web portal users"))
                        .addSchemas("UserStatus", enumSchema(
                                List.of("PENDING", "ACTIVE", "REJECTED", "BLOCKED", "INACTIVE"),
                                "Account lifecycle statuses for users"))
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.values(),
                                "MPEDA stakeholder roles extracted from JWT claims (VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER)"))
                        .addSchemas("CatchStatus", enumSchema(CatchStatus.values(),
                                "Lifecycle status of a catch record (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)"))
                        .addSchemas("LandingStatus", enumSchema(LandingStatus.values(),
                                "Lifecycle status of a landing event (OPEN, CLOSED, REJECTED)"))
                        .addSchemas("LotStatus", enumSchema(LotStatus.values(),
                                "Lifecycle status of a commercial lot (CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED)"))
                        .addSchemas("ProcurementStatus", enumSchema(ProcurementStatus.values(),
                                "Lifecycle status of a catch procurement/variance record (role-specific *_RESERVED e.g. AGENT_RESERVED, *_PENDING_APPROVAL e.g. VESSEL_OWNER_PENDING_APPROVAL, *_CONFIRMED e.g. AGENT_CONFIRMED, RESERVED, PENDING_APPROVAL, CONFIRMED, CANCELLED)"))
                        .addSchemas("SyncStatus", enumSchema(SyncStatus.values(),
                                "Per-record outcome status in offline batch synchronization (APPLIED, DUPLICATE, REJECTED)")));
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
        return enumSchema(Arrays.stream(values).map(Enum::name).toList(), description);
    }

    private Schema<String> enumSchema(List<String> values, String description) {
        return new StringSchema()
                ._enum(values)
                .description(description);
    }
}
