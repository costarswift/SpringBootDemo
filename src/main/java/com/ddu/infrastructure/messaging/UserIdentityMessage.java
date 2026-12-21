package com.ddu.infrastructure.messaging;

import java.time.LocalDate;

public record UserIdentityMessage(
        Long userId,
        String districtCode,
        LocalDate birthday,
        Integer gender
) {
}
