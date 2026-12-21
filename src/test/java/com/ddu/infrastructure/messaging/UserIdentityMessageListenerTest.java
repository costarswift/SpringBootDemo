package com.ddu.infrastructure.messaging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserIdentityMessageListenerTest {

    @Mock
    private IdentityNumberAllocationService identityNumberAllocationService;

    @InjectMocks
    private UserIdentityMessageListener listener;

    @Test
    void shouldDelegateAutomaticGenerationToSharedAllocationService() {
        UserIdentityMessage message = new UserIdentityMessage(
                12L, "110101", LocalDate.of(1990, 1, 1), 1);

        listener.generateIdentityNumber(message);

        verify(identityNumberAllocationService).generateIfMissing(
                12L, "110101", LocalDate.of(1990, 1, 1), 1);
    }
}
