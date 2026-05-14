package com.parkease.payment.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for payment-service.
 *
 * CONSUMES from: booking-service
 *   queue: parkease.payment.events.queue
 *   routing key: booking.checkout
 *   events: BOOKING_CHECKED_OUT
 *
 * PUBLISHES to: notification-service
 *   queue: parkease.payment.notification.queue
 *   routing key: payment.notification
 *   events: PAYMENT_SUCCESS, PAYMENT_FAILED
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.booking-events-queue}")
    private String bookingEventsQueue;

    @Value("${app.rabbitmq.booking-events-routing-key}")
    private String bookingEventsRoutingKey;

    @Value("${app.rabbitmq.payment-notification-queue}")
    private String paymentNotificationQueue;

    @Value("${app.rabbitmq.payment-notification-routing-key}")
    private String paymentNotificationRoutingKey;

    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

    // ── Queue that payment-service CONSUMES ───────────────────────
    @Bean
    public Queue bookingEventsQueue() {
        return QueueBuilder.durable(bookingEventsQueue).build();
    }

    @Bean
    public Binding bookingEventsBinding(TopicExchange parkEaseExchange) {
        return BindingBuilder
                .bind(bookingEventsQueue())
                .to(parkEaseExchange)
                .with(bookingEventsRoutingKey);
    }

    // ── Queue that payment-service PUBLISHES to ───────────────────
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
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}