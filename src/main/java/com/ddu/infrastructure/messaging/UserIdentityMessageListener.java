package com.ddu.infrastructure.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class UserIdentityMessageListener {

    private final IdentityNumberAllocationService identityNumberAllocationService;

    public UserIdentityMessageListener(IdentityNumberAllocationService identityNumberAllocationService) {
        this.identityNumberAllocationService = identityNumberAllocationService;
    }

    @RabbitListener(
            queues = "${app.rabbitmq.user-identity-queue}",
            containerFactory = "userIdentityListenerContainerFactory")
    public void generateIdentityNumber(UserIdentityMessage message) {
        identityNumberAllocationService.generateIfMissing(
                message.userId(), message.districtCode(), message.birthday(), message.gender());
    }
}
