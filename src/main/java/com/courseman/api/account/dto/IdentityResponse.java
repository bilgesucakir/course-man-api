package com.courseman.api.account.dto;

import com.courseman.api.entity.account.AuthIdentityEntity;
import com.courseman.api.entity.account.enums.AuthMethod;
import java.time.Instant;
import java.util.UUID;

/** A way to sign in, as shown to its owner. No subject, hashes or tokens. */
public record IdentityResponse(UUID id, AuthMethod method, String providerEmail, Instant createdAt, Instant lastUsedAt) {

    public static IdentityResponse of(AuthIdentityEntity e) {
        return new IdentityResponse(e.getId(), e.getMethod(), e.getProviderEmail(), e.getCreatedAt(), e.getLastUsedAt());
    }
}
