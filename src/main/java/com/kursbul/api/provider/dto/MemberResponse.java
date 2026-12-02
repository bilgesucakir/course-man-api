package com.kursbul.api.provider.dto;

import com.kursbul.api.entity.provider.enums.ProviderMemberRole;
import java.time.Instant;
import java.util.UUID;

/** A manager of a provider. Visible to the provider's owners only. */
public record MemberResponse(UUID accountId, String firstName, String lastName, String email, ProviderMemberRole role, Instant joinedAt) {
}
