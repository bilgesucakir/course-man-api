package com.courseman.api.account.service;

import com.courseman.api.account.dto.AccountResponse;
import com.courseman.api.account.dto.ChangePasswordRequest;
import com.courseman.api.auth.service.PasswordService;
import com.courseman.api.auth.service.SessionService;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.config.RateLimitProperties;
import com.courseman.api.entity.account.AccountEntity;
import com.courseman.api.entity.account.AuthIdentityEntity;
import com.courseman.api.entity.account.enums.AuthMethod;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.repository.account.AuthIdentityRepository;
import com.courseman.api.security.ratelimit.RateLimiter;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reading an account, changing the password, "log out everywhere". Ownership is checked by the controller (@access). */
@Service
public class AccountService {

    private final AccountRepository accounts;
    private final AuthIdentityRepository identities;
    private final PasswordService passwords;
    private final SessionService sessions;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;

    public AccountService(AccountRepository accounts, AuthIdentityRepository identities, PasswordService passwords,
                          SessionService sessions, RateLimiter rateLimiter, RateLimitProperties limits) {
        this.accounts = accounts;
        this.identities = identities;
        this.passwords = passwords;
        this.sessions = sessions;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @Transactional(readOnly = true)
    public AccountResponse get(UUID accountId) {
        AccountEntity a = accounts.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Not found."));
        return new AccountResponse(a.getId(), a.getAccountType(), a.getEmail(), a.getEmailVerifiedAt() != null,
                a.getFirstName(), a.getLastName(), a.getBirthDate(), a.getStatus(),
                identities.existsByAccount_IdAndMethod(a.getId(), AuthMethod.EMAIL_PASSWORD), a.getCreatedAt());
    }

    /** Changes the password and ends every session (all refresh tokens revoked, token version bumped). */
    @Transactional(noRollbackFor = ApiException.class)
    public void changePassword(UUID accountId, ChangePasswordRequest request, String ip) {
        rateLimiter.check("login-ip", ip, limits.loginPerIp(), limits.loginWindow());
        rateLimiter.check("login-account", accountId.toString(), limits.loginPerAccount(), limits.loginWindow());
        passwords.checkPolicy(request.newPassword());
        AuthIdentityEntity identity = identities.findByAccount_IdAndMethod(accountId, AuthMethod.EMAIL_PASSWORD)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "NO_PASSWORD_IDENTITY", "This account has no password."));
        if (!passwords.verify(request.currentPassword(), identity.getPasswordHash())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "REAUTHENTICATION_FAILED", "The current password is incorrect.");
        }
        identity.setPasswordHash(passwords.hash(request.newPassword()));
        sessions.revokeAll(accountId);
    }

    /** "Log out everywhere". */
    public void revokeAllSessions(UUID accountId) {
        sessions.revokeAll(accountId);
    }
}
