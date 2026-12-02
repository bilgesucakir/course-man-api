package com.courseman.api.auth.social;

import com.courseman.api.account.service.AccountDeletionListener;
import com.courseman.api.entity.account.enums.AuthMethod;
import com.courseman.api.repository.account.AuthIdentityRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** App Store rule: revoke the Apple token when the account is deleted. A failure does not stop the deletion (KVKK). */
@Component
public class AppleRevokeOnDeletionListener implements AccountDeletionListener {

    private final AuthIdentityRepository identities;
    private final AppleTokenService apple;

    public AppleRevokeOnDeletionListener(AuthIdentityRepository identities, AppleTokenService apple) {
        this.identities = identities;
        this.apple = apple;
    }

    @Override
    public void beforeAccountDeleted(UUID accountId) {
        identities.findByAccount_Id(accountId).stream()
                .filter(i -> i.getMethod() == AuthMethod.APPLE)
                .forEach(apple::revoke);
    }
}
