package com.mpeda.app.config;

//import io.swagger.v3.oas.annotations.OpenAPIDefinition;

//import io.swagger.v3.oas.annotations.info.Contact;
//import io.swagger.v3.oas.annotations.info.Info;
//import io.swagger.v3.oas.models.Components;
//import io.swagger.v3.oas.models.OpenAPI;
//import io.swagger.v3.oas.models.security.SecurityRequirement;
//import io.swagger.v3.oas.models.security.SecurityScheme;
//import io.swagger.v3.oas.models.servers.Server;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//
//@Configuration
//@OpenAPIDefinition(
//        info = @Info(
//                title = "Vessel Trip Service API",
//                version = "v1",
//                description = "APIs for managing vessel trips: Create → Assign Vessel → Add Cargo → Depart → Arrive → Unload",
//                contact = @Contact(name = "Vessel Trip Team")
//        )
//)
//public class OpenApiConfig {
//
//    @Bean
//    public OpenAPI customOpenAPI() {
//        return new OpenAPI()
//                .addSecurityItem(new SecurityRequirement().addList("BearerAuth"))
//                .components(new Components().addSecuritySchemes("BearerAuth", new SecurityScheme()
//                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
//                        .description("Paste the JWT issued by the Auth Service")))
//                .servers(List.of(
//                        new Server().url("http://localhost:8087").description("Local server")
//                ));
//    }
//}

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
 * SpringDoc OpenAPI 3.0 Configuration for MPEDA Vessel-Trip-Service
 * Microservice.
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
                                                .description("REST API for MPEDA Vessel Trip Service.")
                                                .contact(new Contact()
                                                                .name("MPEDA Support")
                                                                .email("support@mpeda.gov.in"))
                                                .license(new License()
                                                                .name("Apache 2.0")
                                                                .url("https://springdoc.org")))
                                .servers(List.of(
                                                new Server()
                                                                .url("/vessel-trip")
                                                                .description("Nginx Gateway Path")))
                                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                                .components(new Components()
                                                .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                                                new SecurityScheme()
                                                                                .name(SECURITY_SCHEME_NAME)
                                                                                .type(SecurityScheme.Type.HTTP)
                                                                                .scheme("bearer")
                                                                                .bearerFormat("JWT")
                                                                                .description("Enter your JWT Access Token")));
        }
}
