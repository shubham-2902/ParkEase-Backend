package com.parkease.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class PaymentServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(PaymentServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
        logger.info("=================================================");
        logger.info("  ParkEase Payment Service started on port 8086  ");
        logger.info("  Swagger: http://localhost:8086/swagger-ui.html  ");
        logger.info("  Razorpay: REAL integration ENABLED              ");
        logger.info("  Listens to: booking-service via RabbitMQ        ");
        logger.info("  Calls: booking-service via Feign                ");
        logger.info("=================================================");
    }
}