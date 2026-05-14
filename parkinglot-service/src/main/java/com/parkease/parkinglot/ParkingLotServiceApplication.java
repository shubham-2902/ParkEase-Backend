package com.parkease.parkinglot;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class ParkingLotServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(ParkingLotServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ParkingLotServiceApplication.class, args);
        logger.info("====================================================");
        logger.info("  ParkEase ParkingLot Service started on port 8083  ");
        logger.info("  Swagger: http://localhost:8083/swagger-ui.html    ");
        logger.info("====================================================");
    }
}