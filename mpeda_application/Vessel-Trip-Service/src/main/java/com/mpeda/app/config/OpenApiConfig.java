package com.mpeda.app.config;

import com.mpeda.app.dto.SyncStatus;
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
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Vessel-Trip-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/vessel-trip}")
    private String primaryServerUrl = "/vessel-trip";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Vessel Trip Service API")
                        .version("1.0")
                        .description("""
                                REST API for MPEDA Vessel Trip Lifecycle, Haul Logging, GPS Trail Tracking, \
                                Offline Event Synchronization, and Home-Port Landing Summaries.

                                ### Vessel Trip Workflow
                                1. **Start Trip** (`POST /api/v1/trips/start`): Creates an `ACTIVE` trip with departure port, captain, crew count, and GPS coordinates (idempotent on `vesselId` + `masterUserId` + `departureAt`).
                                2. **Create Haul** (`POST /api/v1/trips/{tripId}/hauls`): Logs a fishing haul against an `ACTIVE` trip (idempotent on `tripId` + `haulNo` + `gearId` + `startedAt`).
                                3. **Capture GPS Point** (`POST /api/v1/hauls/{haulId}/gps`): Records vessel GPS coordinates for a haul (idempotent on `haulId` + `capturedAt` + `latitude` + `longitude`).
                                4. **Offline Sync** (`POST /api/v1/trips/offline-sync`): Batch-ingests queued mobile events (`APPLIED`, `DUPLICATE`, `REJECTED`).
                                5. **Record Arrival** (`POST /api/v1/trips/{tripId}/arrival`): Transitions an `ACTIVE` trip to `ARRIVED` with landing coordinates.
                                6. **Landing & Summary Views** (`GET /api/v1/trips/today`, `GET /api/v1/trips/today/count`): Enriched home-port landing list (via Master-Data-Service) and operational summary counts.

                                ### Role-Based Access Control (RBAC)

                                All `/api/**` endpoints require a valid **Bearer JWT** issued by Identity-Service (`SecurityConfig`: `.requestMatchers("/api/**").authenticated()`). No method-level `@PreAuthorize` role restrictions are enforced on the trip/haul controllers; any authenticated MobileRole or WebRole token is accepted.

                                | Category | Enum | Values |
                                | --- | --- | --- |
                                | Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |
                                | Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |
                                | User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |
                                | Trip Status | TripStatus | DRAFT, ACTIVE, ARRIVED, CLOSED, CANCELLED |
                                | Haul Status | HaulStatus | OPEN, CLOSED |
                                | Sync Status | SyncStatus | APPLIED, DUPLICATE, REJECTED |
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
                        .addSchemas("MobileRole", stringEnumSchema(
                                "Roles assigned to mobile application users",
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT")))
                        .addSchemas("WebRole", stringEnumSchema(
                                "Roles assigned to web portal users",
                                List.of("SUPER_ADMIN", "MPEDA_OFFICER", "OPERATOR")))
                        .addSchemas("UserStatus", stringEnumSchema(
                                "Account lifecycle statuses for users",
                                List.of("PENDING", "ACTIVE", "REJECTED", "BLOCKED", "INACTIVE")))
                        .addSchemas("StakeholderType", enumSchema(
                                "MPEDA stakeholder roles carried in the JWT token",
                                StakeholderType.values()))
                        .addSchemas("TripStatus", enumSchema(
                                "Lifecycle states of a vessel fishing trip: DRAFT, ACTIVE, ARRIVED, CLOSED, CANCELLED",
                                TripStatus.values()))
                        .addSchemas("HaulStatus", enumSchema(
                                "Operational status of a fishing haul: OPEN, CLOSED",
                                HaulStatus.values()))
                        .addSchemas("SyncStatus", enumSchema(
                                "Per-event processing outcome during offline batch synchronization: APPLIED, DUPLICATE, REJECTED",
                                SyncStatus.values())));
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/vessel-trip")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl)) {
            return List.of(directServer, gatewayServer);
        }
        if ("/vessel-trip".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                gatewayServer,
                directServer
        );
    }

    private <E extends Enum<E>> Schema<String> enumSchema(String description, E[] values) {
        return stringEnumSchema(description, Arrays.stream(values).map(Enum::name).toList());
    }

    private Schema<String> stringEnumSchema(String description, List<String> values) {
        StringSchema schema = new StringSchema();
        schema.setDescription(description);
        schema.setEnum(values);
        return schema;
    }
}