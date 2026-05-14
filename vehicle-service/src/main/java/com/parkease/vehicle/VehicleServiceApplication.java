package com.parkease.vehicle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class VehicleServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(VehicleServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(VehicleServiceApplication.class, args);
        logger.info("================================================");
        logger.info("  ParkEase Vehicle Service started on port 8087 ");
        logger.info("  Swagger: http://localhost:8087/swagger-ui.html ");
        logger.info("================================================");
    }
}