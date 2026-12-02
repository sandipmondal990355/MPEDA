package com.mpeda.app.config;

import com.mpeda.app.entity.ShipmentStatus;
import com.mpeda.app.enums.StakeholderType;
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

    @Value("${openapi.server-url:/logistics}")
    private String primaryServerUrl = "/logistics";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Logistics Service API")
                        .version("1.0.0")
                        .description("""
                                REST API for MPEDA Seafood Traceability Logistics Service.

                                ### Shipment Lifecycle
                                `CREATED` → Assign Vehicle & Add Lot Items → `DISPATCHED` → (`IN_TRANSIT`) → `ARRIVED` → `RECEIVED` (or `CANCELLED`)

                                ### Role-Based Access Control (RBAC)

                                | Category | Enum | Values |
                                | --- | --- | --- |
                                | Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |
                                | Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |
                                | User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |
                                | Shipment Status | ShipmentStatus | CREATED, DISPATCHED, IN_TRANSIT, ARRIVED, RECEIVED, CANCELLED |

                                #### Logistics Endpoint RBAC Matrix
                                | Role | Shipment Write (`create`, `vehicle`, `items`, `dispatch`, `arrive`) | Plant Receipt Write (`plant-receipt`) | Read (`search`, `get`, `receipt`, `events`) |
                                | :--- | :---: | :---: | :---: |
                                | `MPEDA_OFFICER` | Yes | Yes | Yes |
                                | `VESSEL_OPERATOR` | Yes | No | Yes |
                                | `AGENT` | Yes | No | Yes |
                                | `EXPORTER` | Yes | No | Yes |
                                | `PROCESSING_UNIT` | Yes | Yes | Yes |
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
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT"),
                                "Roles assigned to mobile application users"))
                        .addSchemas("WebRole", stringEnumSchema(
                                List.of("SUPER_ADMIN", "MPEDA_OFFICER", "OPERATOR"),
                                "Roles assigned to web portal users"))
                        .addSchemas("UserStatus", stringEnumSchema(
                                List.of("PENDING", "ACTIVE", "REJECTED", "BLOCKED", "INACTIVE"),
                                "Account lifecycle statuses for users"))
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.values(),
                                "Stakeholder roles for Role-Based Access Control (RBAC) in the MPEDA traceability platform"))
                        .addSchemas("ShipmentStatus", enumSchema(ShipmentStatus.values(),
                                "Shipment lifecycle status: CREATED -> DISPATCHED -> IN_TRANSIT -> ARRIVED -> RECEIVED (or CANCELLED)")));
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/logistics")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl)) {
            return List.of(directServer, gatewayServer);
        }
        if ("/logistics".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                gatewayServer,
                directServer
        );
    }

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return stringEnumSchema(Arrays.stream(values).map(Enum::name).toList(), description);
    }

    private Schema<String> stringEnumSchema(List<String> values, String description) {
        return new StringSchema()
                ._enum(values)
                .description(description);
    }
}