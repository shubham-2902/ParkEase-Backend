package com.parkease.booking.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * FeignConfig — Forwards security headers from the current request 
 * to downstream microservices (Vehicle, Spot, etc.)
 */
@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return requestTemplate -> {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                
                // Copy headers from Gateway to downstream services
                String userId = request.getHeader("X-User-Id");
                String role   = request.getHeader("X-User-Role");
                
                if (userId != null) {
                    requestTemplate.header("X-User-Id", userId);
                }
                if (role != null) {
                    requestTemplate.header("X-User-Role", role);
                }
            }
        };
    }
}
