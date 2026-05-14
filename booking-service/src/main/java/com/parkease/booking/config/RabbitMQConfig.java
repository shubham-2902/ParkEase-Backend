package com.parkease.booking.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for booking-service.
 *
 * booking-service publishes to THREE queues:
 *
 *  1. notification-queue → notification-service consumes
 *     (all booking events: created, cancelled, checked-in, checked-out, etc.)
 *
 *  2. analytics-queue → analytics-service consumes
 *     (all booking events for metrics)
 *
 *  3. payment-queue → payment-service consumes
 *     (ONLY checkout and cancellation events for payment processing)
 *
 * booking-service does NOT call payment-service via Feign.
 * payment-service is triggered asynchronously via RabbitMQ.
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.notification-queue}")
    private String notificationQueue;

    @Value("${app.rabbitmq.notification-routing-key}")
    private String notificationRoutingKey;

    @Value("${app.rabbitmq.analytics-queue}")
    private String analyticsQueue;

    @Value("${app.rabbitmq.analytics-routing-key}")
    private String analyticsRoutingKey;

    @Value("${app.rabbitmq.payment-queue}")
    private String paymentQueue;

    @Value("${app.rabbitmq.payment-routing-key}")
    private String paymentRoutingKey;

    // ── Exchange ──────────────────────────────────────────────────
    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

    // ── Notification Queue ────────────────────────────────────────
    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(notificationQueue).build();
    }

    @Bean
    public Binding notificationBinding(TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(notificationQueue())
                .to(parkEaseExchange)
                .with(notificationRoutingKey);
    }

    // ── Analytics Queue ───────────────────────────────────────────
    @Bean
    public Queue analyticsQueue() {
        return QueueBuilder.durable(analyticsQueue).build();
    }

    @Bean
    public Binding analyticsBinding(TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(analyticsQueue())
                .to(parkEaseExchange)
                .with(analyticsRoutingKey);
    }

    // ── Payment Queue ─────────────────────────────────────────────
    @Bean
    public Queue paymentQueue() {
        return QueueBuilder.durable(paymentQueue).build();
    }

    @Bean
    public Binding paymentBinding(TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(paymentQueue())
                .to(parkEaseExchange)
                .with(paymentRoutingKey);
    }

    // ── JSON Converter ────────────────────────────────────────────
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}