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
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/}")
    private String primaryServerUrl = "/";

    @Bean
    public OpenAPI customOpenAPI() {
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
                                | Document Category | DocumentCategory | IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO |
                                | Document Status | DocumentStatus | ACTIVE, DELETED, ARCHIVED |

                                **Authentication & RBAC Access Model:**
                                - **JWT Bearer Authentication (`BearerAuth`)**: All `/api/v1/**` endpoints require a valid JWT Access Token.
                                - **Authenticated Stakeholders** (`VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`, `CAPTAIN`, `MPEDA_OFFICER`, `OPERATOR`, `ADMIN`, `SUPER_ADMIN`): Can upload, version, view, filter, stream, and soft-delete their own documents (`/api/v1/documents/**`, owner-scoped).
                                - **`CAPTAIN`**: In `POST /api/v1/documents/resource/filter` and `GET /api/v1/documents/resource/{resourceId}`, retrieves `OWNER_SIGNATURE` documents linked to the requested `resourceId`.
                                - **`SUPER_ADMIN` / `ADMIN`**: Can fetch all active documents for any `resourceId` across all resource types and users via `GET /api/v1/documents/resource/{resourceId}`.
                                - **`MPEDA_OFFICER` / `ADMIN`**: Full privileged inspection, download, version audit, and permanent S3/DB purge access via `/api/v1/admin/documents/**` and `DELETE /api/v1/documents/{id}/permanent` (bypasses ownership checks).
                                """)
                        .contact(new Contact()
                                .name("MPEDA Support")
                                .email("support@mpeda.gov.in")
                                .url("https://mpeda.gov.in"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(buildServers())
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
                        .addSchemas("ResourceType", new StringSchema()
                                ._enum(Arrays.stream(ResourceType.values()).map(Enum::name).toList())
                                .description("Target MPEDA microservice / resource module: IDENTITY_SERVICE, VESSEL_SERVICE, CATCH_SERVICE, LOGISTICS_SERVICE, MASTER_DATA_SERVICE")
                                .example(ResourceType.VESSEL_SERVICE.name()))
                        .addSchemas("DocumentCategory", new StringSchema()
                                ._enum(Arrays.stream(DocumentCategory.values()).map(Enum::name).toList())
                                .description("Classification category of the document: IDENTITY_DOCUMENTS, REGISTRATION_CERTIFICATE, OWNER_SIGNATURE, VESSEL_PHOTO")
                                .example(DocumentCategory.REGISTRATION_CERTIFICATE.name()))
                        .addSchemas("DocumentStatus", new StringSchema()
                                ._enum(Arrays.stream(DocumentStatus.values()).map(Enum::name).toList())
                                .description("Lifecycle status of the document record: ACTIVE, DELETED, ARCHIVED")
                                .example(DocumentStatus.ACTIVE.name())));
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/document")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(directServer, gatewayServer);
        }
        if ("/document".equals(primaryServerUrl)) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                gatewayServer,
                directServer
        );
    }

    private Schema<String> enumSchema(List<String> values, String description) {
        return new StringSchema()
                ._enum(values)
                .description(description);
    }
}
