package com.mpeda.app.config;

import com.mpeda.app.dto.ReportFormat;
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

    @Value("${openapi.server-url:/}")
    private String primaryServerUrl = "/";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Reporting & Audit Service API")
                        .version("1.0")
                        .description("REST API for immutable audit event ingestion, audit trail search, executive dashboard summaries, " +
                                "and regulatory traceability reporting across the MPEDA Seafood Traceability Platform.\n\n" +
                                "All `/api/**` endpoints require a valid stateless JWT Bearer token issued by the MPEDA Identity Service.\n\n" +
                                "### Role-Based Access Control (RBAC)\n\n" +
                                "| Category | Enum | Values |\n" +
                                "| --- | --- | --- |\n" +
                                "| Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |\n" +
                                "| Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |\n" +
                                "| User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |\n" +
                                "| Report Format | ReportFormat | JSON, CSV |\n\n" +
                                "* `POST /api/v1/audit/events`: Any recognized stakeholder role (`MPEDA_OFFICER`, `VESSEL_OPERATOR`, `AGENT`, `EXPORTER`, `PROCESSING_UNIT`).\n" +
                                "* Audit search/timeline, dashboard summary, and all 6 regulatory reports: `MPEDA_OFFICER` only.")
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
                        .addSchemas("MobileRole", stringEnumSchema(
                                "Roles assigned to mobile application users",
                                List.of("SUPER_ADMIN", "ADMIN", "VESSEL_OPERATOR", "CAPTAIN", "AGENT", "EXPORTER", "PROCESSING_UNIT"),
                                "VESSEL_OPERATOR"))
                        .addSchemas("WebRole", stringEnumSchema(
                                "Roles assigned to web portal users",
                                List.of("SUPER_ADMIN", "MPEDA_OFFICER", "OPERATOR"),
                                "MPEDA_OFFICER"))
                        .addSchemas("UserStatus", stringEnumSchema(
                                "Account lifecycle statuses for users",
                                List.of("PENDING", "ACTIVE", "REJECTED", "BLOCKED", "INACTIVE"),
                                "ACTIVE"))
                        .addSchemas("StakeholderType", enumSchema(
                                "Stakeholder roles for Role-Based Access Control (RBAC) in the MPEDA traceability platform.",
                                StakeholderType.values(),
                                StakeholderType.MPEDA_OFFICER.name()))
                        .addSchemas("ReportFormat", enumSchema(
                                "Output format for generated reports. Blank or omitted defaults to JSON.",
                                ReportFormat.values(),
                                ReportFormat.JSON.name())));
    }

    private List<Server> buildServers() {
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");
        Server gatewayServer = new Server()
                .url("/reporting-audit")
                .description("Nginx Gateway Path");

        if ("/".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(directServer, gatewayServer);
        }
        if ("/reporting-audit".equals(primaryServerUrl)) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                directServer,
                gatewayServer
        );
    }

    private static StringSchema enumSchema(String description, Enum<?>[] values, String example) {
        StringSchema schema = new StringSchema();
        schema.setDescription(description);
        schema.setEnum(Arrays.stream(values).map(Enum::name).toList());
        schema.setExample(example);
        return schema;
    }

    private static Schema<String> stringEnumSchema(String description, List<String> values, String example) {
        StringSchema schema = new StringSchema();
        schema.setDescription(description);
        schema.setEnum(values);
        schema.setExample(example);
        return schema;
    }
}
