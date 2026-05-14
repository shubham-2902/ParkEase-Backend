package com.parkease.notification.config;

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

    @Value("${server.port:8088}")
    private String serverPort;

    @Bean
    public OpenAPI notificationServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParkEase — Notification Service API")
                        .description("""
                                Multi-channel notification service.
                                
                                ## How Notifications Work
                                notification-service has NO Feign calls.
                                It ONLY consumes RabbitMQ events.
                                
                                ## Consumes From RabbitMQ
                                - booking-service: BOOKING_* events
                                - payment-service: PAYMENT_* events
                                
                                ## Channels
                                - IN_APP: Saved to DB, shown in driver dashboard
                                - EMAIL: Sent via Gmail SMTP (JavaMailSender)
                                - SMS: Sent via Twilio API
                                - ALL: Sent via all channels
                                
                                ## Key Endpoints
                                - GET /my → all notifications
                                - GET /my/unread → unread count for bell icon
                                - PUT /my/{id}/read → mark as read
                                - POST /broadcast → admin bulk message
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