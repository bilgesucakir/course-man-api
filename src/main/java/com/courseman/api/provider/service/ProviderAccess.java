package com.courseman.api.provider.service;

import com.courseman.api.common.error.ApiException;
import com.courseman.api.entity.activitylog.enums.ActorRole;
import com.courseman.api.entity.provider.ProviderEntity;
import com.courseman.api.entity.provider.ProviderMemberId;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import com.courseman.api.repository.provider.ProviderMemberRepository;
import com.courseman.api.repository.provider.ProviderRepository;
import com.courseman.api.security.AccessService;
import com.courseman.api.security.Caller;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Checks shared by the provider, member, invitation, service-area and location services. The "is a member (or admin)"
 * gate is the {@code @PreAuthorize} on each controller method; this class adds the owner-only rule (403
 * {@code OWNER_ONLY} for STAFF) and loading a provider (404).
 */
@Component
public class ProviderAccess {

    private final AccessService access;
    private final ProviderRepository providers;
    private final ProviderMemberRepository members;

    public ProviderAccess(AccessService access, ProviderRepository providers, ProviderMemberRepository members) {
        this.access = access;
        this.providers = providers;
        this.members = members;
    }

    public ProviderEntity load(UUID providerId) {
        return providers.findById(providerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROVIDER_NOT_FOUND", "Provider not found."));
    }

    /** The caller must be an OWNER of the provider, or an admin. STAFF get 403 OWNER_ONLY. */
    public void requireOwnerOrAdmin(UUID providerId) {
        if (!access.isAdmin() && !access.isProviderOwner(providerId)) {
            throw ownerOnly();
        }
    }

    /** The caller must be an OWNER of the provider (admins do not count: used for deleting the provider). */
    public void requireOwner(UUID providerId) {
        if (!access.isProviderOwner(providerId)) {
            throw ownerOnly();
        }
    }

    public Optional<ProviderMemberRole> roleOf(UUID providerId, UUID accountId) {
        return members.findById(new ProviderMemberId(providerId, accountId)).map(m -> m.getRole());
    }

    /** The role to write in the activity log for the caller acting on this provider. */
    public ActorRole actorRole(UUID providerId) {
        return Caller.actorRole(roleOf(providerId, Caller.accountId()).orElse(null));
    }

    private static ApiException ownerOnly() {
        return new ApiException(HttpStatus.FORBIDDEN, "OWNER_ONLY", "Only an owner of the provider can do this.");
    }
}
