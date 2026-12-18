package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.NoteType;
import jakarta.validation.constraints.*;
import java.time.Instant;

public record NoteCreateRequest(
        @NotNull(message = "type is required") NoteType type,
        @NotBlank(message = "subject is required") @Size(max = 200) String subject,
        @Size(max = 2000) String detail,
        Instant occurredAt) {}
