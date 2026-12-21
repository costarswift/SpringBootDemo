package com.ddu.interfaces.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreateUserRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldRequireNameAndPhoneButAllowOtherFieldsToBeOmitted() {
        CreateUserRequest request = new CreateUserRequest(null, null, null, null, null, null, null);

        assertEquals(2, validator.validate(request).size());
    }

    @Test
    void shouldAllowOptionalUserFieldsToBeOmitted() {
        CreateUserRequest request = new CreateUserRequest("Alice", null, "123456789",
                null, null, null, null);

        assertEquals(0, validator.validate(request).size());
    }
}
