package com.smartrecruitment.application.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class ApplicationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ApplicationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ApplicationEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishSubmitted(ApplicationSubmittedEvent event) {
        send(RabbitMQConfig.ROUTING_KEY_SUBMITTED, event);
    }

    public void publishStatusChanged(ApplicationStatusChangedEvent event) {
        send(RabbitMQConfig.ROUTING_KEY_STATUS_CHANGED, event);
    }

    private void send(String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, routingKey, event);
        } catch (AmqpException ex) {
            log.warn("Impossible de publier l'événement RabbitMQ ({}): {}", routingKey, ex.getMessage());
        }
    }
}
