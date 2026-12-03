package com.kursbul.api.admin.dto;

import com.kursbul.api.account.dto.AccountResponse;
import com.kursbul.api.entity.provider.enums.ProviderMemberRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An account as {@link AccountResponse} (with its status) plus the providers it manages. Never a hash, token or code. */
public record AdminAccountResponse(AccountResponse account, List<Membership> memberships) {

    public record Membership(UUID providerId, String providerName, ProviderMemberRole role, Instant joinedAt) {
    }
}
