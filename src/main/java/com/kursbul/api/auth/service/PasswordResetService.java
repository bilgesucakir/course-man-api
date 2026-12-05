package com.kursbul.api.auth.service;

import com.kursbul.api.auth.dto.PasswordResetConfirmRequest;
import com.kursbul.api.common.error.ApiException;
import com.kursbul.api.config.RateLimitProperties;
import com.kursbul.api.entity.account.AccountEntity;
import com.kursbul.api.entity.account.AuthIdentityEntity;
import com.kursbul.api.entity.account.OneTimeCodeEntity;
import com.kursbul.api.entity.account.enums.AuthMethod;
import com.kursbul.api.entity.account.enums.OneTimeCodePurpose;
import com.kursbul.api.mail.CodeEmail;
import com.kursbul.api.mail.EmailSender;
import com.kursbul.api.repository.account.AccountRepository;
import com.kursbul.api.repository.account.AuthIdentityRepository;
import com.kursbul.api.security.ratelimit.RateLimiter;
import java.time.Clock;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Forgot password: request a code by email, confirm it with a new password. Revokes every session. */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private final AccountRepository accounts;
    private final AuthIdentityRepository identities;
    private final OneTimeCodeService codes;
    private final SessionService sessions;
    private final PasswordService passwords;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final Clock clock;

    public PasswordResetService(AccountRepository accounts, AuthIdentityRepository identities, OneTimeCodeService codes,
                                SessionService sessions, PasswordService passwords, EmailSender emailSender,
                                RateLimiter rateLimiter, RateLimitProperties limits, Clock clock) {
        this.accounts = accounts;
        this.identities = identities;
        this.codes = codes;
        this.sessions = sessions;
        this.passwords = passwords;
        this.emailSender = emailSender;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
        this.clock = clock;
    }

    /**
     * Always completes normally, so the controller answers 202 the same way for known and unknown emails.
     * A code is sent only for an existing account that has a password, and not more often than once a minute.
     */
    public void request(String email, String ip) {
        rateLimiter.check("reset-request-ip", ip, limits.resetRequestPerIp(), limits.resetRequestWindow());
        rateLimiter.check("reset-request-account", email, limits.resetRequestPerAccount(), limits.resetRequestWindow());

        Optional<AccountEntity> account = accounts.findByEmail(email);
        if (account.isEmpty() || !identities.existsByAccount_IdAndMethod(account.get().getId(), AuthMethod.EMAIL_PASSWORD)) {
            return;
        }
        try {
            codes.issueIfAllowed(account.get().getId(), OneTimeCodePurpose.RESET_PASSWORD).ifPresent(code ->
                    emailSender.sendCode(new CodeEmail(account.get().getId(), account.get().getEmail(), OneTimeCodePurpose.RESET_PASSWORD, code, account.get().getLanguage())));
        } catch (RuntimeException e) {
            log.warn("Could not send password reset code for account {}: {}", account.get().getId(), e.getClass().getSimpleName());
        }
    }

    /** Sets the new password, uses the code, and ends all sessions. Unknown email and wrong code give the same error. */
    @Transactional(noRollbackFor = ApiException.class)
    public void confirm(PasswordResetConfirmRequest request, String ip) {
        rateLimiter.check("code-ip", ip, limits.codeAttemptPerIp(), limits.codeAttemptWindow());
        rateLimiter.check("code-account", request.email(), limits.codeAttemptPerAccount(), limits.codeAttemptWindow());
        passwords.checkPolicy(request.newPassword());

        AccountEntity account = accounts.findByEmail(request.email()).orElseThrow(OneTimeCodeService::invalid);
        OneTimeCodeEntity code = codes.check(account.getId(), OneTimeCodePurpose.RESET_PASSWORD, request.code());
        AuthIdentityEntity identity = identities.findByAccount_IdAndMethod(account.getId(), AuthMethod.EMAIL_PASSWORD)
                .orElseThrow(OneTimeCodeService::invalid);

        identity.setPasswordHash(passwords.hash(request.newPassword()));
        codes.consume(code);
        if (account.getEmailVerifiedAt() == null) {
            // The code was delivered to this address, which proves the owner controls it.
            account.setEmailVerifiedAt(clock.instant());
        }
        sessions.revokeAll(account.getId());
    }
}
