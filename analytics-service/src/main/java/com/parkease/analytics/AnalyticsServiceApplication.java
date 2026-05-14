package com.parkease.analytics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class AnalyticsServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(AnalyticsServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(
            AnalyticsServiceApplication.class, args);
        logger.info("====================================================");
        logger.info("  ParkEase Analytics Service started on port 8089   ");
        logger.info("  Swagger: http://localhost:8089/swagger-ui.html     ");
        logger.info("  Consumes: ALL booking events from RabbitMQ         ");
        logger.info("  NO Feign calls — pure event-driven                 ");
        logger.info("====================================================");
    }
}