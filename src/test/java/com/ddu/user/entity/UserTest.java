package com.ddu.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserTest {

    @Test
    void shouldCalculateAgeFromBirthday() {
        User user = new User();
        user.setBirthday(LocalDate.now().minusYears(30));

        assertEquals(30, user.getAge());
    }

    @Test
    void shouldReturnNullAgeWhenBirthdayIsMissing() {
        assertNull(new User().getAge());
    }
}
