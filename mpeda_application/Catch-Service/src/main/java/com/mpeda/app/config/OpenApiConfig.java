package com.mpeda.app.config;

//import io.swagger.v3.oas.models.Components;
//import io.swagger.v3.oas.models.OpenAPI;
//import io.swagger.v3.oas.models.info.Contact;
//import io.swagger.v3.oas.models.info.Info;
//import io.swagger.v3.oas.models.info.License;
//import io.swagger.v3.oas.models.security.SecurityRequirement;
//import io.swagger.v3.oas.models.security.SecurityScheme;
//import io.swagger.v3.oas.models.servers.Server;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//
///**
// * SpringDoc OpenAPI 3.0 Configuration for MPEDA Catch-service Microservice.
// */
//@Configuration
//public class OpenApiConfig {
//
//    private static final String SECURITY_SCHEME_NAME = "BearerAuth";
//
//    @Bean
//    public OpenAPI procurementOpenAPI() {
//        return new OpenAPI()
//                .info(new Info()
//                        .title("MPEDA Seafood Traceability - Catch-service Service API")
//                        .description("Enterprise REST APIs for managing Catch-service operations and batch tracking.")
//                        .version("1.0.0")
//                        .contact(new Contact()
//                                .name("MPEDA Seafood Traceability Tech Team")
//                                .email("support@mpeda.gov.in")
//                                .url("https://mpeda.gov.in"))
//                        .license(new License()
//                                .name("Government of India / MPEDA Proprietary")
//                                .url("https://mpeda.gov.in")))
//                .servers(List.of(
//                        new Server().url("/").description("Default Gateway Path")
//                ))
//                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
//                .components(new Components()
//                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
//                                .name(SECURITY_SCHEME_NAME)
//                                .type(SecurityScheme.Type.HTTP)
//                                .scheme("bearer")
//                                .bearerFormat("JWT")
//                                .description("Enter JWT Bearer token issued by Auth Service (e.g. Bearer eyJhbGci...)")));
//    }
//}


import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "BearerAuth";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MPEDA Catch Service API")
                        .version("1.0")
                        .description("REST API for MPEDA Catch Service.")
                        .contact(new Contact()
                                .name("MPEDA Support")
                                .email("support@mpeda.gov.in"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://springdoc.org")))
                .servers(List.of(
                        new Server()
                                .url("/catch")
                                .description("Nginx Gateway Path"),
                        new Server()
                                .url("/")
                                .description("Local Server")
                ))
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