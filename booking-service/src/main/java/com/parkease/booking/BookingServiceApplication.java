package com.parkease.booking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableScheduling
public class BookingServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
        logger.info("================================================");
        logger.info("  ParkEase Booking Service started on port 8085 ");
        logger.info("  Depends on: vehicle-service, spot-service,    ");
        logger.info("              parkinglot-service                 ");
        logger.info("  Triggers:   payment-service via RabbitMQ      ");
        logger.info("================================================");
    }
}