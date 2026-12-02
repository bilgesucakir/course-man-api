package com.courseman.api.account.service;

import com.courseman.api.auth.service.OneTimeCodeService;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.config.RateLimitProperties;
import com.courseman.api.entity.account.AccountEntity;
import com.courseman.api.entity.account.OneTimeCodeEntity;
import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import com.courseman.api.mail.CodeEmail;
import com.courseman.api.mail.EmailSender;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.security.ratelimit.RateLimiter;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Email verification and the DELETE_ACCOUNT code mail. */
@Service
public class EmailVerificationService {

    private final AccountRepository accounts;
    private final OneTimeCodeService codes;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final Clock clock;

    public EmailVerificationService(AccountRepository accounts, OneTimeCodeService codes, EmailSender emailSender,
                                    RateLimiter rateLimiter, RateLimitProperties limits, Clock clock) {
        this.accounts = accounts;
        this.codes = codes;
        this.emailSender = emailSender;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void confirm(UUID accountId, String code, String ip) {
        limitCodeAttempts(accountId, ip);
        AccountEntity account = load(accountId);
        if (account.getEmailVerifiedAt() != null) {
            return; // already verified: nothing to do
        }
        OneTimeCodeEntity entity = codes.check(accountId, OneTimeCodePurpose.VERIFY_EMAIL, code);
        codes.consume(entity);
        account.setEmailVerifiedAt(clock.instant());
    }

    /** Sends a new verification code. 429 CODE_COOLDOWN when the last one was sent less than a minute ago. */
    public void resend(UUID accountId, String ip) {
        limitResend(accountId, ip);
        AccountEntity account = load(accountId);
        if (account.getEmailVerifiedAt() != null) {
            return;
        }
        send(account, OneTimeCodePurpose.VERIFY_EMAIL);
    }

    /** Sends a DELETE_ACCOUNT code. Only for accounts without a password (the others confirm with their password). */
    public void sendDeletionCode(UUID accountId, boolean hasPassword, String ip) {
        if (hasPassword) {
            throw new ApiException(HttpStatus.CONFLICT, "PASSWORD_REAUTH_REQUIRED",
                    "This account confirms deletion with its password.");
        }
        limitResend(accountId, ip);
        send(load(accountId), OneTimeCodePurpose.DELETE_ACCOUNT);
    }

    private void send(AccountEntity account, OneTimeCodePurpose purpose) {
        String code = codes.issue(account.getId(), purpose);
        emailSender.sendCode(new CodeEmail(account.getId(), account.getEmail(), purpose, code));
    }

    private AccountEntity load(UUID accountId) {
        return accounts.findById(accountId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
    }

    private void limitCodeAttempts(UUID accountId, String ip) {
        rateLimiter.check("code-ip", ip, limits.codeAttemptPerIp(), limits.codeAttemptWindow());
        rateLimiter.check("code-account", accountId.toString(), limits.codeAttemptPerAccount(), limits.codeAttemptWindow());
    }

    private void limitResend(UUID accountId, String ip) {
        rateLimiter.check("resend-ip", ip, limits.resendPerIp(), limits.resendWindow());
        rateLimiter.check("resend-account", accountId.toString(), limits.resendPerAccount(), limits.resendWindow());
    }
}
