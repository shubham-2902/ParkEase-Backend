package com.parkease.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for notification-service.
 *
 * notification-service ONLY CONSUMES — never publishes.
 *
 * Consumes from:
 *  1. parkease.notification.queue
 *     (booking events: CREATED, CANCELLED, CHECKED_IN, etc.)
 *
 *  2. parkease.payment.notification.queue
 *     (payment events: SUCCESS, FAILED, REFUNDED)
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.booking-notification-queue}")
    private String bookingNotificationQueue;

    @Value("${app.rabbitmq.booking-notification-routing-key}")
    private String bookingNotificationRoutingKey;

    @Value("${app.rabbitmq.payment-notification-queue}")
    private String paymentNotificationQueue;

    @Value("${app.rabbitmq.payment-notification-routing-key}")
    private String paymentNotificationRoutingKey;

    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

    // ── Booking notifications queue ───────────────────────────────
    @Bean
    public Queue bookingNotificationQueue() {
        return QueueBuilder.durable(bookingNotificationQueue).build();
    }

    @Bean
    public Binding bookingNotificationBinding(
            TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(bookingNotificationQueue())
                .to(parkEaseExchange)
                .with(bookingNotificationRoutingKey);
    }

    // ── Payment notifications queue ───────────────────────────────
    @Bean
    public Queue paymentNotificationQueue() {
        return QueueBuilder.durable(paymentNotificationQueue).build();
    }

    @Bean
    public Binding paymentNotificationBinding(
            TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(paymentNotificationQueue())
                .to(parkEaseExchange)
                .with(paymentNotificationRoutingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory) {
        RabbitTemplate template =
            new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}