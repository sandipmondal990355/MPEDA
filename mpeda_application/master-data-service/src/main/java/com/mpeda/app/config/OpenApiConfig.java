package com.mpeda.app.config;

import com.mpeda.app.entity.enums.GeneralStatus;
import com.mpeda.app.entity.enums.HaulStatus;
import com.mpeda.app.entity.enums.VesselStatus;
import com.mpeda.app.enums.MobileRole;
import com.mpeda.app.enums.StakeholderType;
import com.mpeda.app.enums.UserStatus;
import com.mpeda.app.enums.WebRole;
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
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Master-Data-Service Microservice.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Value("${openapi.server-url:/master-data}")
    private String primaryServerUrl = "/master-data";

    @Bean
    public OpenAPI masterDataOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Seafood Traceability - Master-Data-Service API")
                        .description("Enterprise REST APIs for managing MPEDA Master Data (species, harbours, landing centres, " +
                                "fishing gears, presentations, reference values, vessels, hauls, vehicles, processing plants, and exporters).\n\n" +
                                "### Role-Based Access Control (RBAC)\n\n" +
                                "| Category | Enum | Values |\n" +
                                "| --- | --- | --- |\n" +
                                "| Mobile Roles | MobileRole | SUPER_ADMIN, ADMIN, VESSEL_OPERATOR, CAPTAIN, AGENT, EXPORTER, PROCESSING_UNIT |\n" +
                                "| Web Roles | WebRole | SUPER_ADMIN, MPEDA_OFFICER, OPERATOR |\n" +
                                "| User Statuses | UserStatus | PENDING, ACTIVE, REJECTED, BLOCKED, INACTIVE |\n" +
                                "| General Status | GeneralStatus | ACTIVE, INACTIVE |\n" +
                                "| Haul Status | HaulStatus | OPEN, CLOSED |\n" +
                                "| Vessel Status | VesselStatus | ACTIVE, INACTIVE, SUSPENDED, REJECT |")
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
                        .addSchemas("MobileRole", enumSchema(MobileRole.values(),
                                "Roles assigned to mobile application users"))
                        .addSchemas("WebRole", enumSchema(WebRole.values(),
                                "Roles assigned to web portal users"))
                        .addSchemas("UserStatus", enumSchema(UserStatus.values(),
                                "Account lifecycle statuses for users"))
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.values(),
                                "Unified RBAC role enum covering all MobileRole and WebRole values"))
                        .addSchemas("GeneralStatus", enumSchema(GeneralStatus.values(),
                                "General operational lifecycle status for master data records (ACTIVE, INACTIVE)"))
                        .addSchemas("HaulStatus", enumSchema(HaulStatus.values(),
                                "Operational lifecycle status for fishing hauls (OPEN, CLOSED)"))
                        .addSchemas("VesselStatus", enumSchema(VesselStatus.values(),
                                "Operational and compliance status for fishing vessels (ACTIVE, INACTIVE, SUSPENDED, REJECT)")));
    }

    @Bean
    public OpenApiCustomizer publicEndpointsSecurityCustomizer() {
        return openApi -> {
            if (openApi.getPaths() != null && openApi.getPaths().get("/api/v1/harbours") != null) {
                var getOperation = openApi.getPaths().get("/api/v1/harbours").getGet();
                if (getOperation != null) {
                    // Override global BearerAuth requirement so Swagger UI does not require/lock this public endpoint
                    getOperation.setSecurity(Collections.emptyList());
                }
            }
        };
    }

    private List<Server> buildServers() {
        Server gatewayServer = new Server()
                .url("/master-data")
                .description("Nginx Gateway Path");
        Server directServer = new Server()
                .url("/")
                .description("Direct Service URL");

        if ("/".equals(primaryServerUrl)) {
            return List.of(directServer, gatewayServer);
        }
        if ("/master-data".equals(primaryServerUrl) || primaryServerUrl == null || primaryServerUrl.isBlank()) {
            return List.of(gatewayServer, directServer);
        }
        return List.of(
                new Server().url(primaryServerUrl).description("Configured Service URL"),
                gatewayServer,
                directServer
        );
    }

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return new StringSchema()
                ._enum(Arrays.stream(values).map(Enum::name).toList())
                .description(description);
    }
}
