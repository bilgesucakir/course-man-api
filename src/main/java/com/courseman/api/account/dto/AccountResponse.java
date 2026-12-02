package com.courseman.api.account.dto;

import com.courseman.api.entity.account.enums.AccountStatus;
import com.courseman.api.entity.account.enums.AccountType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** What an account looks like to its owner or an admin. No hashes, tokens or codes. */
public record AccountResponse(
        UUID id,
        AccountType accountType,
        String email,
        boolean emailVerified,
        String firstName,
        String lastName,
        LocalDate birthDate,
        AccountStatus status,
        boolean hasPassword,
        Instant createdAt) {
}
