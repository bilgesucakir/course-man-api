package com.courseman.api.account.service;

import com.courseman.api.account.dto.IdentityResponse;
import com.courseman.api.account.dto.LinkAppleRequest;
import com.courseman.api.account.dto.LinkGoogleRequest;
import com.courseman.api.auth.service.SocialAccountStore;
import com.courseman.api.auth.social.AppleTokenService;
import com.courseman.api.auth.social.SocialIdentity;
import com.courseman.api.auth.social.SocialVerifiers;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.config.RateLimitProperties;
import com.courseman.api.entity.account.AuthIdentityEntity;
import com.courseman.api.entity.account.enums.AuthMethod;
import com.courseman.api.repository.account.AuthIdentityRepository;
import com.courseman.api.security.ratelimit.RateLimiter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The sign-in methods of the signed-in account: list, link Google / Apple, unlink. Ownership is checked by the
 * controller (@access.isSelf); linking needs a verified email (SecurityConfig allow-list).
 */
@Service
public class IdentityService {

    private final AuthIdentityRepository identities;
    private final SocialAccountStore store;
    private final SocialVerifiers verifiers;
    private final AppleTokenService apple;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;

    public IdentityService(AuthIdentityRepository identities, SocialAccountStore store, SocialVerifiers verifiers,
                           AppleTokenService apple, RateLimiter rateLimiter, RateLimitProperties limits) {
        this.identities = identities;
        this.store = store;
        this.verifiers = verifiers;
        this.apple = apple;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @Transactional(readOnly = true)
    public List<IdentityResponse> list(UUID accountId) {
        return identities.findByAccount_Id(accountId).stream()
                .sorted(Comparator.comparing(AuthIdentityEntity::getCreatedAt))
                .map(IdentityResponse::of).toList();
    }

    public IdentityResponse linkGoogle(UUID accountId, LinkGoogleRequest request, String ip) {
        limit(accountId, ip);
        SocialIdentity id = verifiers.get(AuthMethod.GOOGLE).verify(request.idToken(), null);
        return IdentityResponse.of(store.link(accountId, id, null));
    }

    public IdentityResponse linkApple(UUID accountId, LinkAppleRequest request, String ip) {
        limit(accountId, ip);
        SocialIdentity id = verifiers.get(AuthMethod.APPLE).verify(request.identityToken(), request.rawNonce());
        String refreshEnc = apple.exchangeForStorage(id.audience(), request.authorizationCode()).orElse(null);
        return IdentityResponse.of(store.link(accountId, id, refreshEnc));
    }

    /** Removes a Google / Apple sign-in. The last way to log in cannot be removed. Unlinking Apple revokes its token. */
    @Transactional
    public void unlink(UUID accountId, UUID identityId) {
        AuthIdentityEntity identity = identities.findByIdAndAccount_Id(identityId, accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
        if (identity.getMethod() == AuthMethod.EMAIL_PASSWORD) {
            throw new ApiException(HttpStatus.CONFLICT, "PASSWORD_NOT_UNLINKABLE", "The password sign-in cannot be removed here.");
        }
        if (identities.countByAccount_Id(accountId) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "LAST_LOGIN_METHOD", "This is your only way to log in, so it cannot be removed.");
        }
        if (identity.getMethod() == AuthMethod.APPLE) {
            apple.revoke(identity);
        }
        identities.delete(identity);
    }

    private void limit(UUID accountId, String ip) {
        rateLimiter.check("social-ip", ip, limits.loginPerIp(), limits.loginWindow());
        rateLimiter.check("social-account", accountId.toString(), limits.loginPerAccount(), limits.loginWindow());
    }
}
