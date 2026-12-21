package com.ddu.interfaces.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String name,
        @Min(0) @Max(9) Integer gender,
        @NotBlank @Size(max = 32) String phone,
        LocalDate birthday,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String identityNumber,
        @Valid AddressRequest address
) {
}
