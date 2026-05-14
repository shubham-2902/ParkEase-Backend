package com.parkease.booking.config;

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

    @Value("${server.port:8085}")
    private String serverPort;

    @Bean
    public OpenAPI bookingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParkEase — Booking Service API")
                        .description("""
                                Core orchestration service.
                                
                                ## Correct Dependency Flow
                                vehicle-service → booking-service → payment-service
                                
                                ## Feign Calls (Synchronous)
                                - vehicle-service  : validate vehicle ownership
                                - spot-service     : reserve/occupy/release spot
                                - parkinglot-service: update available spots
                                
                                ## RabbitMQ Events (Async)
                                BOOKING_CREATED    → notification + analytics
                                BOOKING_CHECKED_IN → notification + analytics
                                BOOKING_CHECKED_OUT→ notification + analytics + payment
                                BOOKING_CANCELLED  → notification + analytics + payment
                                BOOKING_EXTENDED   → notification + analytics
                                BOOKING_EXPIRED    → notification + analytics + payment
                                
                                ## Note
                                Payment is triggered via RabbitMQ on checkout.
                                booking-service does NOT call payment-service via Feign.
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