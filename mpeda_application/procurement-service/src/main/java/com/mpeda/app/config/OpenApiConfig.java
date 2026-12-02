package com.mpeda.app.config;

import com.mpeda.app.entity.enums.AllocationStatus;
import com.mpeda.app.entity.enums.LedgerEntryType;
import com.mpeda.app.entity.enums.ProcurementStatus;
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

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Procurement Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/procurement}")
    private String primaryServerUrl = "/procurement";

    @Bean
    public OpenAPI procurementOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Seafood Traceability - Procurement Service API")
                        .description("""
                                Enterprise REST APIs for managing seafood procurement orders, atomic catch lot quantity allocations, live inventory balances, and immutable audit ledger entries.

                                ### Procurement & Allocation Workflow
                                1. **Initialize Lot Balance** (`POST /api/v1/quantity-balances/initialize`): Register the initial available quantity for a catch source lot.
                                2. **Reserve Quantity** (`POST /api/v1/allocations/reserve`): Atomically reserve lot quantity for a buyer using an idempotency key (`RESERVED`).
                                3. **Confirm or Release Allocation**:
                                   - `POST /api/v1/allocations/{id}/confirm`: Move `RESERVED` quantity to `CONFIRMED` allocated inventory.
                                   - `POST /api/v1/allocations/{id}/release`: Release `RESERVED` quantity back to available inventory (`RELEASED`).
                                4. **Create & Manage Procurements**:
                                   - `POST /api/v1/procurements`: Create a procurement order (`DRAFT`) with its initial line item.
                                   - `POST /api/v1/procurements/{id}/items`: Append additional catch lot line items to active procurements.
                                   - `POST /api/v1/procurements/{id}/evidence`: Attach invoice/receipt document evidence.
                                5. **Audit Movements** (`GET /api/v1/quantity-ledger`): Inspect the immutable ledger (`RESERVE`, `RELEASE`, `CONFIRM`, `ADJUST`).

                                ### Role-Based Access Control (RBAC)

                                | Category | Enum | Values |
                                | --- | --- | --- |
                                | Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |
                                | Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |
                                | User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |
                                | Procurement Status | ProcurementStatus | DRAFT, RESERVED, CONFIRMED, CANCELLED, CLOSED |
                                | Allocation Status | AllocationStatus | RESERVED, CONFIRMED, RELEASED |
                                | Ledger Entry Type | LedgerEntryType | RESERVE, RELEASE, CONFIRM, ADJUST |

                                ### Endpoint Permission Matrix
                                | Role | Read Endpoints | Procurement & Allocation Write | Balance Initialization |
                                | :--- | :---: | :---: | :---: |
                                | `MPEDA_OFFICER` | ✅ | ✅ | ✅ |
                                | `EXPORTER` | ✅ | ✅ | ❌ |
                                | `PROCESSING_UNIT` | ✅ | ✅ | ✅ |
                                | `AGENT` | ✅ | ✅ | ✅ |
                                | `VESSEL_OPERATOR` | ✅ | ❌ | ✅ |
                                """)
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
                        .addSchemas("StakeholderType", new StringSchema()
                                ._enum(Arrays.stream(StakeholderType.values()).map(Enum::name).toList())
                                .description("Stakeholder roles for Role-Based Access Control (RBAC): VESSEL_OPERATOR, AGENT, EXPORTER, PROCESSING_UNIT, MPEDA_OFFICER"))
                        .addSchemas("ProcurementStatus", new StringSchema()
                                ._enum(Arrays.stream(ProcurementStatus.values()).map(Enum::name).toList())
                                .description("Procurement lifecycle status: DRAFT, RESERVED, CONFIRMED, CANCELLED, CLOSED"))
                        .addSchemas("AllocationStatus", new StringSchema()
                                ._enum(Arrays.stream(AllocationStatus.values()).map(Enum::name).toList())
                                .description("Lot quantity allocation status: RESERVED, CONFIRMED, RELEASED"))
                        .addSchemas("LedgerEntryType", new StringSchema()
                                ._enum(Arrays.stream(LedgerEntryType.values()).map(Enum::name).toList())
                                .description("Quantity ledger audit entry type: RESERVE, RELEASE, CONFIRM, ADJUST")));
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/procurement")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl)) {
            return List.of(directServer, gatewayServer);
        }
        if ("/procurement".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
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
