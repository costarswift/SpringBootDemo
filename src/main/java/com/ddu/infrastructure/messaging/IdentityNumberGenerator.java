package com.ddu.infrastructure.messaging;

import cn.orionsec.kit.lang.utils.identity.IdCards;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;

public final class IdentityNumberGenerator {

    private static final Set<Integer> VALID_GENDERS = Set.of(0, 1, 2, 9);

    private IdentityNumberGenerator() {
    }

    public static String generate(
            String districtCode, LocalDate birthday, int sequence, Integer gender) {
        validateInputs(districtCode, birthday, gender);
        if (sequence < 1 || sequence > 999) {
            throw new IllegalArgumentException("sequence must be between 001 and 999");
        }
        int identitySequence = sequence;
        if (identitySequence % 2 != gender % 2) {
            identitySequence++;
        }
        if (identitySequence > 999) {
            throw new IllegalArgumentException(
                    "sequence cannot be represented for the requested gender");
        }

        String numberWithoutCheckCode = districtCode
                + birthday.format(DateTimeFormatter.BASIC_ISO_DATE)
                + String.format("%03d", identitySequence);
        return numberWithoutCheckCode
                + Character.toUpperCase(IdCards.getCheckCode18(numberWithoutCheckCode));
    }

    static void validateInputs(String districtCode, LocalDate birthday, Integer gender) {
        if (districtCode == null || !districtCode.matches("\\d{6}")) {
            throw new IllegalArgumentException("districtCode must contain exactly 6 digits");
        }
        if (birthday == null) {
            throw new IllegalArgumentException("birthday is required to generate an identity number");
        }
        if (gender == null || !VALID_GENDERS.contains(gender)) {
            throw new IllegalArgumentException("gender must be one of 0, 1, 2, or 9");
        }
    }
}
