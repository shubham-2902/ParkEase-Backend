package com.parkease.payment.config;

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

    @Value("${server.port:8086}")
    private String serverPort;

    @Bean
    public OpenAPI paymentServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ParkEase — Payment Service API (Razorpay)")
                        .description("""
                                Real Razorpay payment integration.
                                
                                ## Razorpay Payment Flow
                        		Step 1: POST /payments/create-order
                                → Returns razorpayOrderId + keyId
                        
                        Step 2: Frontend opens Razorpay modal
                                → User completes payment
                                → Razorpay returns orderId + paymentId + signature
                        
                        Step 3: POST /payments/verify
                                → Backend verifies HMAC signature
                                → Marks payment PAID or FAILED
                        
                        		## Dependency Flow
                                booking-service → [RabbitMQ] → payment-service
                                payment-service → [Feign] → booking-service
                                
                                ## Security
                                Signature is ALWAYS verified server-side.
                                Never trusted from frontend.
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