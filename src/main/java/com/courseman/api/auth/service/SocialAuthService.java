package com.courseman.api.auth.service;

import com.courseman.api.auth.dto.AppleSignInRequest;
import com.courseman.api.auth.dto.GoogleSignInRequest;
import com.courseman.api.auth.dto.SocialCompleteRequest;
import com.courseman.api.auth.dto.SocialSignInResponse;
import com.courseman.api.auth.service.SocialAccountStore.Kind;
import com.courseman.api.auth.service.SocialAccountStore.Lookup;
import com.courseman.api.auth.social.AppleTokenService;
import com.courseman.api.auth.social.SignupTokenService;
import com.courseman.api.auth.social.SocialIdentity;
import com.courseman.api.auth.social.SocialVerifiers;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.config.RateLimitProperties;
import com.courseman.api.entity.account.enums.AuthMethod;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.repository.account.AuthIdentityRepository;
import com.courseman.api.security.ratelimit.RateLimiter;
import java.time.Clock;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Sign in with Google / Apple (doc 13). Not transactional on purpose: token verification and the Apple call are
 * network work; the database steps run in {@link SocialAccountStore} and {@link AccountRegistrar}.
 * <ol>
 *   <li>identity (method, subject) exists: account must be ACTIVE, then a session;</li>
 *   <li>no identity, the provider email matches a VERIFIED account: link, then a session (an unverified account: 409);</li>
 *   <li>otherwise SIGNUP_REQUIRED with a signup token; {@link #complete} creates the account.</li>
 * </ol>
 */
@Service
public class SocialAuthService {

    private final SocialVerifiers verifiers;
    private final SocialAccountStore store;
    private final SignupTokenService signupTokens;
    private final AppleTokenService apple;
    private final SessionService sessions;
    private final AccountRegistrar registrar;
    private final AccountRepository accounts;
    private final AuthIdentityRepository identities;
    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final Clock clock;

    public SocialAuthService(SocialVerifiers verifiers, SocialAccountStore store, SignupTokenService signupTokens,
                             AppleTokenService apple, SessionService sessions, AccountRegistrar registrar,
                             AccountRepository accounts, AuthIdentityRepository identities, RateLimiter rateLimiter,
                             RateLimitProperties limits, Clock clock) {
        this.verifiers = verifiers;
        this.store = store;
        this.signupTokens = signupTokens;
        this.apple = apple;
        this.sessions = sessions;
        this.registrar = registrar;
        this.accounts = accounts;
        this.identities = identities;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
        this.clock = clock;
    }

    public SocialSignInResponse signInWithGoogle(GoogleSignInRequest request, String ip) {
        limitByIp(ip);
        SocialIdentity id = verifiers.get(AuthMethod.GOOGLE).verify(request.idToken(), null);
        return proceed(id, null, request.deviceLabel(), null, null);
    }

    public SocialSignInResponse signInWithApple(AppleSignInRequest request, String ip) {
        limitByIp(ip);
        SocialIdentity id = verifiers.get(AuthMethod.APPLE).verify(request.identityToken(), request.rawNonce());
        return proceed(id, request.authorizationCode(), request.deviceLabel(), request.firstName(), request.lastName());
    }

    private SocialSignInResponse proceed(SocialIdentity id, String authorizationCode, String deviceLabel, String firstName, String lastName) {
        Lookup lookup = store.lookup(id);
        String refreshEnc = id.method() == AuthMethod.APPLE
                ? apple.exchangeForStorage(id.audience(), authorizationCode).orElse(null) : null;
        switch (lookup.kind()) {
            case EXISTING_IDENTITY -> store.touch(lookup.identityId(), id, refreshEnc);
            case LINKABLE_ACCOUNT -> store.link(lookup.accountId(), id, refreshEnc);
            case NEW_ACCOUNT -> {
                String token = signupTokens.issue(id.method(), id.subject(), id.email(), refreshEnc);
                return SocialSignInResponse.signupRequired(token, id.email(),
                        firstName != null ? firstName : id.firstName(), lastName != null ? lastName : id.lastName());
            }
        }
        return SocialSignInResponse.session(sessions.startSession(lookup.accountId(), deviceLabel));
    }

    /** Creates the account from a signup token. Same rules as email sign-up: 18+, consents, no role. */
    public SocialSignInResponse complete(SocialCompleteRequest request, String ip) {
        limitByIp(ip);
        SignupTokenService.Claims claims = signupTokens.parse(request.signupToken());
        AgePolicy.requireAdult(request.birthDate(), clock);
        if (identities.findByMethodAndSubject(claims.method(), claims.subject()).isPresent()) {
            throw SocialAccountStore.inUse();
        }
        if (accounts.existsByEmail(claims.email())) {
            throw accountExists();
        }
        UUID accountId;
        try {
            accountId = registrar.createSocial(new AccountRegistrar.SocialRegistration(claims.method(), claims.subject(), claims.email(),
                    claims.refreshTokenEnc(), request.firstName(), request.lastName(), request.birthDate(), request.accountType(),
                    request.acceptedTermsVersion(), request.acceptedPrivacyVersion()));
        } catch (DataIntegrityViolationException e) {
            // A parallel request won the race: the identity, or else the email, is taken now.
            throw identities.findByMethodAndSubject(claims.method(), claims.subject()).isPresent() ? SocialAccountStore.inUse() : accountExists();
        }
        return SocialSignInResponse.session(sessions.startSession(accountId, request.deviceLabel()));
    }

    private void limitByIp(String ip) {
        rateLimiter.check("social-ip", ip, limits.loginPerIp(), limits.loginWindow());
    }

    private static ApiException accountExists() {
        return new ApiException(HttpStatus.CONFLICT, "ACCOUNT_EXISTS", "An account with this email already exists. Sign in again to link it.");
    }
}
