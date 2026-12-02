package com.courseman.api.account.service;

import com.courseman.api.account.dto.DeleteAccountRequest;
import com.courseman.api.auth.service.OneTimeCodeService;
import com.courseman.api.auth.service.PasswordService;
import com.courseman.api.auth.social.SocialIdentity;
import com.courseman.api.auth.social.SocialVerifiers;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.config.RateLimitProperties;
import com.courseman.api.entity.account.AuthIdentityEntity;
import com.courseman.api.entity.account.enums.AuthMethod;
import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.repository.account.AuthIdentityRepository;
import com.courseman.api.repository.activitylog.ActivityLogRepository;
import com.courseman.api.repository.provider.ProviderMemberRepository;
import com.courseman.api.security.ratelimit.RateLimiter;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes an account for real (doc 07): the account row (the database cascades to identities, tokens, codes, consents,
 * applications, reviews...) and the activity log entries, which have no foreign key and are deleted explicitly.
 * <p>Needs re-authentication: the current password, or for accounts without a password a DELETE_ACCOUNT email code
 * or a fresh Google ID token / Apple identity token (+ rawNonce) of this account (issued in the last 5 minutes). An account that is the only OWNER of a provider cannot be deleted
 * until ownership is handed over (409 SOLE_PROVIDER_OWNER).
 */
@Service
public class AccountDeletionService {

    private final AccountRepository accounts;
    private final AuthIdentityRepository identities;
    private final ProviderMemberRepository members;
    private final ActivityLogRepository activityLog;
    private final OneTimeCodeService codes;
    private final PasswordService passwords;
    private final ObjectProvider<AccountDeletionListener> listeners;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final SocialVerifiers verifiers;
    private final Clock clock;

    public AccountDeletionService(AccountRepository accounts, AuthIdentityRepository identities, ProviderMemberRepository members,
                                  ActivityLogRepository activityLog, OneTimeCodeService codes, PasswordService passwords,
                                  ObjectProvider<AccountDeletionListener> listeners, RateLimiter rateLimiter, RateLimitProperties limits,
                                  SocialVerifiers verifiers, Clock clock) {
        this.verifiers = verifiers;
        this.clock = clock;
        this.accounts = accounts;
        this.identities = identities;
        this.members = members;
        this.activityLog = activityLog;
        this.codes = codes;
        this.passwords = passwords;
        this.listeners = listeners;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    public boolean hasPassword(UUID accountId) {
        return identities.existsByAccount_IdAndMethod(accountId, AuthMethod.EMAIL_PASSWORD);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void delete(UUID accountId, DeleteAccountRequest request, String ip) {
        rateLimiter.check("code-ip", ip, limits.codeAttemptPerIp(), limits.codeAttemptWindow());
        rateLimiter.check("code-account", accountId.toString(), limits.codeAttemptPerAccount(), limits.codeAttemptWindow());
        accounts.findById(accountId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));

        reauthenticate(accountId, request);

        if (!members.findProviderIdsWhereSoleOwner(accountId, ProviderMemberRole.OWNER).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "SOLE_PROVIDER_OWNER",
                    "You are the only owner of a provider. Hand over the ownership before deleting your account.");
        }

        listeners.orderedStream().forEach(l -> l.beforeAccountDeleted(accountId));
        activityLog.deleteAllForAccount(accountId);
        accounts.deleteById(accountId);
        accounts.flush();
    }

    private static final Duration MAX_TOKEN_AGE = Duration.ofMinutes(5);

    /** A Google / Apple token proves it is the person: valid token, an identity of THIS account, issued in the last 5 minutes. */
    private void reauthenticateWithProvider(UUID accountId, AuthMethod method, String token, String rawNonce) {
        SocialIdentity id;
        try {
            id = verifiers.get(method).verify(token, rawNonce);
        } catch (ApiException e) {
            if (e.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) {
                throw e;
            }
            throw reauthFailed();
        }
        Instant now = clock.instant();
        boolean fresh = id.issuedAt() != null && id.issuedAt().isAfter(now.minus(MAX_TOKEN_AGE));
        boolean mine = identities.findByMethodAndSubject(method, id.subject())
                .filter(i -> i.getAccount().getId().equals(accountId)).isPresent();
        if (!fresh || !mine) {
            throw reauthFailed();
        }
    }

    private static ApiException reauthFailed() {
        return new ApiException(HttpStatus.FORBIDDEN, "REAUTHENTICATION_FAILED", "Sign in again with Google or Apple to delete the account.");
    }

    /** A code is not marked as used: it is deleted together with the account, in the same transaction. */
    private void reauthenticate(UUID accountId, DeleteAccountRequest request) {
        if (request != null && request.googleIdToken() != null && !request.googleIdToken().isBlank()) {
            reauthenticateWithProvider(accountId, AuthMethod.GOOGLE, request.googleIdToken(), null);
            return;
        }
        if (request != null && request.appleIdentityToken() != null && !request.appleIdentityToken().isBlank()) {
            reauthenticateWithProvider(accountId, AuthMethod.APPLE, request.appleIdentityToken(), request.rawNonce());
            return;
        }
        Optional<AuthIdentityEntity> password = identities.findByAccount_IdAndMethod(accountId, AuthMethod.EMAIL_PASSWORD);
        if (password.isPresent()) {
            if (request == null || request.password() == null || request.password().isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "REAUTHENTICATION_REQUIRED", "Send your current password to delete the account.");
            }
            if (!passwords.verify(request.password(), password.get().getPasswordHash())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "REAUTHENTICATION_FAILED", "The password is incorrect.");
            }
            return;
        }
        if (request == null || request.code() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "REAUTHENTICATION_REQUIRED", "Send the code from the deletion email.");
        }
        codes.check(accountId, OneTimeCodePurpose.DELETE_ACCOUNT, request.code());
    }
}
