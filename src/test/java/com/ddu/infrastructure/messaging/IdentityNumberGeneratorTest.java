package com.ddu.infrastructure.messaging;

import cn.orionsec.kit.lang.utils.identity.IdCards;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdentityNumberGeneratorTest {

    @Test
    void shouldGenerateIdentityNumberWithSequenceAndStandardCheckCode() {
        String identityNumber = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 1, 1);

        assertEquals("11010119900101001", identityNumber.substring(0, 17));
        assertEquals(18, identityNumber.length());
        assertEquals(Character.toUpperCase(
                IdCards.getCheckCode18(identityNumber.substring(0, 17))),
                identityNumber.charAt(17));
    }

    @Test
    void shouldGenerateThreeDigitSequenceAboveNinetyNine() {
        String identityNumber = IdentityNumberGenerator.generate(
                "110101", LocalDate.of(1990, 1, 1), 100, 1);

        assertEquals("11010119900101101", identityNumber.substring(0, 17));
        assertEquals(18, identityNumber.length());
    }

    @Test
    void shouldRejectInvalidDistrictCodeSequenceAndGender() {
        assertThrows(IllegalArgumentException.class,
                () -> IdentityNumberGenerator.generate(
                        "123", LocalDate.of(1990, 1, 1), 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> IdentityNumberGenerator.generate(
                        "110101", LocalDate.of(1990, 1, 1), 1000, 1));
        assertThrows(IllegalArgumentException.class,
                () -> IdentityNumberGenerator.generate(
                        "110101", LocalDate.of(1990, 1, 1), 1, 3));
    }
}
