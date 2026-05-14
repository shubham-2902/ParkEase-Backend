package com.parkease.parkinglot.config;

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

/**
 * Swagger / OpenAPI 3.0 Configuration for ParkingLot Service
 *
 * Access Swagger UI at: http://localhost:8083/swagger-ui.html
 * Access API Docs at:   http://localhost:8083/api-docs
 *
 * JWT Bearer token can be added via the "Authorize" button
 * in the Swagger UI to test protected endpoints.
 */
@Configuration
public class SwaggerConfig {

    @Value("${server.port:8083}")
    private String serverPort;

    @Bean
    public OpenAPI parkingLotServiceOpenAPI() {
        return new OpenAPI()
                // ── API Info ───────────────────────────────────────
                .info(new Info()
                        .title("ParkEase — ParkingLot Service API")
                        .description("""
                                Manages parking lot profiles, geo-proximity search,
                                and admin approval workflow.
                                
                                ## Key Features
                                - Create and manage parking lots
                                - Haversine-based nearby lot search
                                - Admin approval / rejection flow
                                - Available spot count management
                                
                                ## Authentication
                                Most endpoints require a JWT Bearer token.
                                Public endpoints (search, nearby) do not require auth.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("ParkEase Platform Team")
                                .email("dev@parkease.com")
                                .url("https://parkease.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))

                // ── Server URLs ────────────────────────────────────
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local Development Server"),
                        new Server()
                                .url("http://localhost:8080")
                                .description("Via API Gateway")
                ))

                // ── JWT Security Scheme ────────────────────────────
                .addSecurityItem(new SecurityRequirement()
                        .addList("bearerAuth"))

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