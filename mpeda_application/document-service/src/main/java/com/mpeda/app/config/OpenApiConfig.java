package com.mpeda.app.config;

import com.mpeda.app.enums.DocumentCategory;
import com.mpeda.app.enums.DocumentStatus;
import com.mpeda.app.enums.ResourceType;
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
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Document-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";
    private static final String GATEWAY_PREFIX = "/document";

    @Value("${openapi.server-url:auto}")
    private String configuredServerUrl = "auto";

    @Bean
    public OpenAPI customOpenAPI() {
        // Leave servers unset so SpringDoc resolves the server base URL per request via ServerBaseUrlCustomizer.
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Document Management Service API")
                        .version("1.0")
                        .description("""
                                REST API for uploading, versioning, viewing, filtering, and streaming MPEDA documents backed by AWS S3.

                                ### Role-Based Access Control (RBAC)

                                | Category | Enum | Values |
                                | --- | --- | --- |
                                | Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |
                                | Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |
                                | User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |
                                | Resource Type | ResourceType | IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE |
                                | Document Category | DocumentCategory | IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO, AGENT_PROCUREMENT, EXPORTER_PROCUREMENT, PU_PROCUREMENT, AGENT_SIGNATURE, EXPORTER_SIGNATURE |
                                | Document Status | DocumentStatus | ACTIVE, DELETED, ARCHIVED |

                                **Authentication & RBAC Access Model:**
                                - **JWT Bearer Authentication (`BearerAuth`)**: All `/api/v1/**` endpoints require a valid JWT Access Token.
                                - **Authenticated Stakeholders** (`VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`, `CAPTAIN`, `MPEDA_OFFICER`, `OPERATOR`, `ADMIN`, `SUPER_ADMIN`): Can upload, version, view, filter, stream, and soft-delete their own documents (`/api/v1/documents/**`, owner-scoped).
                                - **`CAPTAIN`**: In `POST /api/v1/documents/resource/filter`, `GET /api/v1/documents/resource/{resourceType}/{resourceId}`, and single-document read endpoints (`GET /{id}`, `GET /{id}/versions`, `GET /{id}/download`), retrieves their own uploads plus all active `VESSEL_SERVICE` documents and `OWNER_SIGNATURE` documents; in `GET /api/v1/documents/resource/{resourceId}`, retrieves `OWNER_SIGNATURE` documents linked to the requested `resourceId`.
                                - **`SUPER_ADMIN` / `ADMIN` / `MPEDA_OFFICER`**: Can fetch all active documents for any `resourceId` via `GET /api/v1/documents/resource/{resourceType}/{resourceId}` and `POST /api/v1/documents/resource/filter` (and `SUPER_ADMIN` / `ADMIN` across all resource types via `GET /api/v1/documents/resource/{resourceId}`).
                                - **`MPEDA_OFFICER` / `ADMIN`**: Full privileged inspection, download, version audit, and permanent S3/DB purge access via `/api/v1/admin/documents/**` and `DELETE /api/v1/documents/{id}/permanent` (bypasses ownership checks).
                                """)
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
                        .addSchemas("MobileRole", enumSchema(
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT"),
                                "Roles assigned to mobile application users"))
                        .addSchemas("WebRole", enumSchema(
                                List.of("SUPER_ADMIN", "MPEDA_OFFICER", "OPERATOR"),
                                "Roles assigned to web portal users"))
                        .addSchemas("UserStatus", enumSchema(
                                List.of("PENDING", "ACTIVE", "REJECTED", "BLOCKED", "INACTIVE"),
                                "Account lifecycle statuses for users"))
                        .addSchemas("StakeholderType", enumSchema(
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT", "MPEDA_OFFICER", "OPERATOR"),
                                "Unified RBAC role enum covering all MobileRole and WebRole values"))
                        .addSchemas("ResourceType", enumSchema(
                                ResourceType.values(),
                                "Target MPEDA microservice / resource module: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE")
                                .example(ResourceType.VESSEL_SERVICE.name()))
                        .addSchemas("DocumentCategory", enumSchema(
                                DocumentCategory.values(),
                                "Classification category of the document: IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO, AGENT_PROCUREMENT, EXPORTER_PROCUREMENT, PU_PROCUREMENT, AGENT_SIGNATURE, EXPORTER_SIGNATURE")
                                .example(DocumentCategory.REGISTRATION_CERTIFICATE.name()))
                        .addSchemas("DocumentStatus", enumSchema(
                                DocumentStatus.values(),
                                "Lifecycle status of the document record: ACTIVE, DELETED, ARCHIVED")
                                .example(DocumentStatus.ACTIVE.name())));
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
