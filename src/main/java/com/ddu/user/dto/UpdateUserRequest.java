package com.ddu.user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateUserRequest(
        @Pattern(regexp = ".*\\S.*") @Size(max = 100) String name,
        @Pattern(regexp = ".*\\S.*") @Size(max = 32) String phone,
        LocalDate birthday,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String identityNumber,
        @Valid AddressRequest address
) {
}
