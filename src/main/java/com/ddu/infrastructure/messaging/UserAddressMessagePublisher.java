package com.ddu.infrastructure.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class UserAddressMessagePublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String queueName;

    public UserAddressMessagePublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.user-address-queue}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.queueName = queueName;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(UserAddressMessage message) {
        rabbitTemplate.convertAndSend(queueName, message);
    }
}
