package com.mpeda.app.config;

import com.mpeda.app.enums.CatchStatus;
import com.mpeda.app.enums.LandingStatus;
import com.mpeda.app.enums.LotStatus;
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
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Catch Service.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/catch}")
    private String primaryServerUrl = "/catch";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Catch Service API")
                        .version("1.0")
                        .description("""
                                REST API for MPEDA Catch, Landing, Lot Management, Offline Sync, and End-to-End Traceability.

                                ### Domain Workflow
                                1. **Catch Recording (`/api/v1/catches`)**: Record multi-species catch items with GPS coordinates, fishing gear, haul references, and batch offline synchronization (`/offline-sync`).
                                2. **Landing Management (`/api/v1/landings`)**: Create trip landings at landing centres, attach submitted/validated catches as landing items, and close or reject landings.
                                3. **Lot Creation & Allocation (`/api/v1/lots`)**: Group landing stock into traceable commercial lots (explicit item allocation or FIFO oldest-catch-first auto-allocation).
                                4. **Traceability (`/api/v1/traceability/{lotId}`)**: Retrieve the complete chain from Lot -> Landing -> Source Catch records.

                                ### Role-Based Access Control (RBAC)

                                | Category | Enum | Values |
                                | --- | --- | --- |
                                | Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |
                                | Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |
                                | User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |
                                | Stakeholder Roles | StakeholderType | VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER |
                                | Catch Status | CatchStatus | DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED |
                                | Landing Status | LandingStatus | OPEN, CLOSED, REJECTED |
                                | Lot Status | LotStatus | CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED |
                                | Sync Status | SyncStatus | APPLIED, DUPLICATE, REJECTED |

                                All `/api/**` endpoints require a valid JWT Bearer token (`Authorization: Bearer <token>`).
                                `/swagger-ui/**`, `/v3/api-docs/**`, and `/actuator/**` are publicly accessible (`permitAll`).
                                *Note: Currently `SecurityConfig` enforces `authenticated()` on all `/api/**` endpoints without controller-level `@PreAuthorize` restrictions; any valid authenticated JWT token is accepted.*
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
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.class,
                                "MPEDA stakeholder roles extracted from JWT claims (VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER)"))
                        .addSchemas("CatchStatus", enumSchema(CatchStatus.class,
                                "Lifecycle status of a catch record (DRAFT, SUBMITTED, VALIDATED, ALLOCATED, CLOSED, REJECTED)"))
                        .addSchemas("LandingStatus", enumSchema(LandingStatus.class,
                                "Lifecycle status of a landing event (OPEN, CLOSED, REJECTED)"))
                        .addSchemas("LotStatus", enumSchema(LotStatus.class,
                                "Lifecycle status of a commercial lot (CREATED, AVAILABLE, PARTIALLY_ALLOCATED, FULLY_ALLOCATED, CLOSED)"))
                        .addSchemas("SyncStatus", enumSchema(SyncStatus.class,
                                "Per-record outcome status in offline batch synchronization (APPLIED, DUPLICATE, REJECTED)")));
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/catch")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl)) {
            return List.of(directServer, gatewayServer);
        }
        if ("/catch".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                gatewayServer,
                directServer
        );
    }

    private Schema<String> enumSchema(List<String> values, String description) {
        StringSchema schema = new StringSchema();
        schema.setEnum(values);
        schema.setDescription(description);
        return schema;
    }

    private <E extends Enum<E>> Schema<String> enumSchema(Class<E> enumClass, String description) {
        return enumSchema(
                Arrays.stream(enumClass.getEnumConstants()).map(Enum::name).toList(),
                description
        );
    }
}
