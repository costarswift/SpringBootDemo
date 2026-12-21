package com.ddu.infrastructure.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class UserIdentityMessagePublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String queueName;

    public UserIdentityMessagePublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.user-identity-queue}") String queueName) {
        this.rabbitTemplate = rabbitTemplate;
        this.queueName = queueName;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(UserIdentityMessage message) {
        rabbitTemplate.convertAndSend(queueName, message);
    }
}
