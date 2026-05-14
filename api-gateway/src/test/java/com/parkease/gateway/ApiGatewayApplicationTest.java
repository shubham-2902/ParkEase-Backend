package com.parkease.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "eureka.client.register-with-eureka=false",
    "eureka.client.fetch-registry=false",
    "spring.cloud.gateway.discovery.locator.enabled=false"
})
class ApiGatewayApplicationTest {

    @Test
    void contextLoads() {
        // Context loads = gateway is correctly configured
    }
}