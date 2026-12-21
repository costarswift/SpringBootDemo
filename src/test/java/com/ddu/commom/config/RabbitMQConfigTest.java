package com.ddu.commom.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RabbitMQConfigTest {

    private final RabbitMQConfig rabbitMQConfig = new RabbitMQConfig();

    @Test
    void shouldRouteRejectedIdentityMessagesToDeadLetterQueue() {
        Queue identityQueue = rabbitMQConfig.userIdentityQueue("user.identity.queue");

        assertEquals("", identityQueue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("user.identity.queue.dlq",
                identityQueue.getArguments().get("x-dead-letter-routing-key"));
        assertEquals("user.identity.queue.dlq",
                rabbitMQConfig.userIdentityDeadLetterQueue("user.identity.queue").getName());
    }
}
