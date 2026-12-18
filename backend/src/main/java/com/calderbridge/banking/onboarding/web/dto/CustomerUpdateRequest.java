package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.CustomerStatus;
import jakarta.validation.constraints.*;

public record CustomerUpdateRequest(
        @NotBlank(message = "firstName is required") @Size(max = 80) String firstName,
        @NotBlank(message = "lastName is required") @Size(max = 80) String lastName,
        @NotBlank(message = "email is required") @Email @Size(max = 160) String email,
        @Size(max = 40) String phone,
        CustomerStatus status) {}
