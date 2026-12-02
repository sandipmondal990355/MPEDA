package com.mpeda.app.config;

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
                        .title("MPEDA Seafood Traceability - Vessel-Trip-Service API")
                        .description("REST APIs for managing vessel trips, hauls, GPS trails, offline sync, and today's landings.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("MPEDA Seafood Traceability Tech Team")
                                .email("support@mpeda.gov.in")
                                .url("https://mpeda.gov.in"))
                        .license(new License()
                                .name("Government of India / MPEDA Proprietary")
                                .url("https://mpeda.gov.in")))
                .servers(buildServers())
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter JWT Bearer token issued by Identity-Service."))
                        .addSchemas("TripStatus", enumSchema(TripStatus.values(),
                                "Lifecycle statuses for a vessel trip"))
                        .addSchemas("HaulStatus", enumSchema(HaulStatus.values(),
                                "Lifecycle statuses for a fishing haul"))
                        .addSchemas("StakeholderType", enumSchema(StakeholderType.values(),
                                "Stakeholder role types recognized by Vessel-Trip-Service")));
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

    private <E extends Enum<E>> Schema<String> enumSchema(E[] values, String description) {
        return new StringSchema()
                ._enum(Arrays.stream(values).map(Enum::name).toList())
                .description(description);
    }
}
