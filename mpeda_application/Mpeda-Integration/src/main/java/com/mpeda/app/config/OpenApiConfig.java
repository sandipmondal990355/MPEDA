package com.mpeda.app.config;

import com.mpeda.app.enums.PayloadFormat;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.SubmissionStatus;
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
                        .title("MPEDA Integration Service API")
                        .version("1.0")
                        .description("REST API for the MPEDA External Portal Integration Service. " +
                                "Handles idempotent regulatory submission creation, outbound transmission and retry " +
                                "execution to the MPEDA portal, external status tracking, date-window reconciliation, " +
                                "integration endpoint health monitoring, and inbound MPEDA webhook callbacks.\n\n" +
                                "All `/api/v1/**` endpoints require a valid stateless Bearer JWT token (`Authorization: Bearer <token>`). " +
                                "Requests without a valid JWT return `401 Unauthorized`; requests lacking required privileges return `403 Forbidden`.\n\n" +
                                "### Role-Based Access Control (RBAC)\n\n" +
                                "| Category | Enum | Values |\n" +
                                "| --- | --- | --- |\n" +
                                "| Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |\n" +
                                "| Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |\n" +
                                "| User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |\n" +
                                "| Payload Format | PayloadFormat | JSON, XML, CSV |\n" +
                                "| Submission Status | SubmissionStatus | CREATED, QUEUED, SUBMITTED, ACKNOWLEDGED, REJECTED, RETRYING, FAILED |")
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
                                "Recognized MPEDA stakeholder roles / RBAC types"))
                        .addSchemas("PayloadFormat", enumSchema(PayloadFormat.values(),
                                "Supported payload formats for MPEDA portal submissions"))
                        .addSchemas("SubmissionStatus", enumSchema(SubmissionStatus.values(),
                                "Lifecycle statuses of an MPEDA integration submission")));
    }

    private List<Server> buildServers() {
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");
        Server gatewayServer = new Server()
                .url("/mpeda-integration")
                .description("Nginx Gateway Path");

        if ("/".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(directServer, gatewayServer);
        }
        if ("/mpeda-integration".equals(primaryServerUrl)) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                directServer,
                gatewayServer
        );
    }

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return new StringSchema()
                ._enum(Arrays.stream(values).map(Enum::name).toList())
                .description(description);
    }

    private Schema<String> stringEnumSchema(List<String> values, String description) {
        return new StringSchema()
                ._enum(values)
                .description(description);
    }
}