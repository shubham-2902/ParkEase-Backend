package com.parkease.analytics.config;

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

    @Value("${server.port:8089}")
    private String serverPort;

    @Bean
    public OpenAPI analyticsServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParkEase — Analytics Service API")
                        .description("""
                                Occupancy, revenue, and platform analytics.
                                
                                ## How Analytics Works
                                - NO Feign calls — pure event-driven
                                - Consumes ALL booking events from RabbitMQ
                                - Stores BookingLog (raw events)
                                - Stores OccupancyLog (periodic snapshots)
                                
                                ## Key Metrics
                                - Real-time occupancy rate per lot
                                - Peak hours analysis (top 5 busiest hours)
                                - Revenue report with daily breakdown
                                - Spot type utilisation (which types booked most)
                                - Average parking duration
                                - Platform-wide summary for admin
                                
                                ## Occupancy Classification
                                FULL   → >= 90%
                                HIGH   → >= 70%
                                MEDIUM → >= 40%
                                LOW    → < 40%
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("ParkEase Platform Team")
                                .email("dev@parkease.com"))
                        .license(new License().name("Apache 2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local Development Server"),
                        new Server()
                                .url("http://localhost:8080")
                                .description("Via API Gateway")
                ))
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
                                            "Enter JWT token from " +
                                            "POST /api/v1/auth/login"
                                        )
                        )
                );
    }
}