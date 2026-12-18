package com.calderbridge.banking.onboarding.web.dto;

import com.calderbridge.banking.onboarding.domain.NoteType;
import java.time.Instant;

public record NoteResponse(Long id, NoteType type, String subject, String detail, Instant occurredAt) {}
