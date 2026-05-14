package com.parkease.spot.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Value("${server.port:8084}")
    private String serverPort;

    @Bean
    public OpenAPI spotServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParkEase — Spot Service API")
                        .description("""
                                Manages individual parking spaces within each lot.
                                
                                ## Key Features
                                - Single and bulk spot creation
                                - Spot type filtering (COMPACT, STANDARD, LARGE, EV, MOTORBIKE)
                                - Status lifecycle: AVAILABLE → RESERVED → OCCUPIED → AVAILABLE
                                - EV charging and handicapped spot filtering
                                - Floor-level spot breakdown
                                
                                ## Internal Endpoints
                                /reserve, /occupy, /release are called internally
                                by booking-service via Feign Client.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("ParkEase Platform Team")
                                .email("dev@parkease.com"))
                        .license(new License()
                                .name("Apache 2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local Development Server"),
                        new Server()
                                .url("http://localhost:8080")
                                .description("Via API Gateway")
                ))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .name("bearerAuth")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description(
                                            "Enter JWT token from /api/v1/auth/login"
                                        )
                        )
                );
    }
}