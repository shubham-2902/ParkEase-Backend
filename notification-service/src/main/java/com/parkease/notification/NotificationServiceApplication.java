package com.parkease.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync    // Enables @Async for email/SMS sending
public class NotificationServiceApplication {

    private static final Logger logger =
        LoggerFactory.getLogger(NotificationServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(
            NotificationServiceApplication.class, args);
        logger.info("====================================================");
        logger.info("  ParkEase Notification Service started on port 8088");
        logger.info("  Swagger: http://localhost:8088/swagger-ui.html     ");
        logger.info("  Email: JavaMailSender (Gmail SMTP)                 ");
        logger.info("  SMS: Twilio API                                    ");
        logger.info("  Consumes: booking + payment RabbitMQ events        ");
        logger.info("====================================================");
    }
}