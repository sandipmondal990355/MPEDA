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
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Catch-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/catch}")
    private String primaryServerUrl = "/catch";

    @Bean
    public OpenAPI catchOpenAPI() {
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
                                "| Procurement Status | ProcurementStatus | RESERVED, AGENT_RESERVED, EXPORTER_RESERVED, VESSEL_OPERATOR_RESERVED, CAPTAIN_RESERVED, PROCESSING_UNIT_RESERVED, MPEDA_OFFICER_RESERVED, OPERATOR_RESERVED, ADMIN_RESERVED, SUPER_ADMIN_RESERVED, CONFIRMED, CANCELLED |\n" +
                                "| Sync Status | SyncStatus | APPLIED, DUPLICATE, REJECTED |")
                        .version("1.0.0")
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
                                "Lifecycle status of a catch procurement/variance record (role-specific *_RESERVED e.g. AGENT_RESERVED, RESERVED, CONFIRMED, CANCELLED)"))
                        .addSchemas("SyncStatus", enumSchema(SyncStatus.values(),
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

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return enumSchema(Arrays.stream(values).map(Enum::name).toList(), description);
    }

    private Schema<String> enumSchema(List<String> values, String description) {
        return new StringSchema()
                ._enum(values)
                .description(description);
    }
}
