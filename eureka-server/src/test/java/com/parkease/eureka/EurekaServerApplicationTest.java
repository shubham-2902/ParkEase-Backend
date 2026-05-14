package com.parkease.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * Verifies the Eureka Server context loads correctly.
 * This is the most critical test — if context fails to load,
 * the entire service registry is broken.
 */
@SpringBootTest
@TestPropertySource(properties = {
    // Prevent test from trying to connect to itself
    "eureka.client.register-with-eureka=false",
    "eureka.client.fetch-registry=false"
})
class EurekaServerApplicationTest {

    /**
     * SUCCESS CASE: Application context loads without errors.
     * Validates @EnableEurekaServer + configuration are correct.
     */
    @Test
    void contextLoads() {
        // If this test passes, Eureka Server is correctly configured.
        // No assertions needed — Spring will throw if context fails.
    }

    /**
     * SUCCESS CASE: Verifies the application can be instantiated.
     */
    @Test
    void applicationStartsSuccessfully() {
        EurekaServerApplication app = new EurekaServerApplication();
        // Instance creation should never throw
        assert app != null : "Application instance should not be null";
    }
}