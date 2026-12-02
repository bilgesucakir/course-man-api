package com.courseman.api.security;

import com.courseman.api.entity.account.enums.AccountType;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import com.courseman.api.repository.provider.ProviderMemberRepository;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Ownership checks for {@code @PreAuthorize}, used as {@code @access} in SpEL, for example
 * {@code @PreAuthorize("@access.isSelfOrAdmin(#accountId)")}. Every endpoint that takes an id must use one of these.
 * Provider checks read provider_member from the database each time.
 */
@Component("access")
public class AccessService {

    private final ProviderMemberRepository members;

    public AccessService(ProviderMemberRepository members) {
        this.members = members;
    }

    public boolean isSelf(UUID accountId) {
        AccountPrincipal p = principal();
        return p != null && accountId != null && p.accountId().equals(accountId);
    }

    public boolean isSelfOrAdmin(UUID accountId) {
        return isSelf(accountId) || isAdmin();
    }

    public boolean isAdmin() {
        AccountPrincipal p = principal();
        return p != null && p.accountType() == AccountType.ADMIN;
    }

    public boolean isProviderMember(UUID providerId) {
        AccountPrincipal p = principal();
        return p != null && providerId != null && members.isMember(providerId, p.accountId());
    }

    public boolean isProviderOwner(UUID providerId) {
        AccountPrincipal p = principal();
        return p != null && providerId != null && members.hasRole(providerId, p.accountId(), ProviderMemberRole.OWNER);
    }

    private static AccountPrincipal principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AccountPrincipal p ? p : null;
    }
}
