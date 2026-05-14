package com.parkease.analytics.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Config for analytics-service.
 *
 * analytics-service ONLY CONSUMES — never publishes.
 *
 * Consumes from: parkease.analytics.queue
 * (published by booking-service on all booking events)
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.analytics-queue}")
    private String analyticsQueue;

    @Value("${app.rabbitmq.analytics-routing-key}")
    private String analyticsRoutingKey;

    @Bean
    public TopicExchange parkEaseExchange() {
        return new TopicExchange(exchange, true, false);
    }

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