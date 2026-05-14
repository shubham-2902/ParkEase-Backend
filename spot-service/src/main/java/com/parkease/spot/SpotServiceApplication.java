package com.parkease.spot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class SpotServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(SpotServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(SpotServiceApplication.class, args);
        logger.info("==============================================");
        logger.info("  ParkEase Spot Service started on port 8084 ");
        logger.info("  Swagger: http://localhost:8084/swagger-ui.html");
        logger.info("==============================================");
    }
}