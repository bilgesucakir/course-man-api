package com.courseman.api.auth.service;

import com.courseman.api.common.crypto.TokenHasher;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.entity.account.OneTimeCodeEntity;
import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import com.courseman.api.repository.account.AccountRepository;
import com.courseman.api.repository.account.OneTimeCodeRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-time codes for email verification, password reset and account deletion.
 * 6 digits, HMAC-SHA256(pepper) stored, 15 minutes, single use, 5 wrong tries kill the code, 60 seconds between
 * two codes of the same purpose. Issuing a new code kills the older unused codes of the same purpose.
 */
@Service
public class OneTimeCodeService {

    public static final Duration TTL = Duration.ofMinutes(15);
    public static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    public static final int MAX_FAILED_ATTEMPTS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OneTimeCodeRepository codes;
    private final AccountRepository accounts;
    private final TokenHasher hasher;
    private final Clock clock;

    public OneTimeCodeService(OneTimeCodeRepository codes, AccountRepository accounts, TokenHasher hasher, Clock clock) {
        this.codes = codes;
        this.accounts = accounts;
        this.hasher = hasher;
        this.clock = clock;
    }

    /** Creates a code and returns it in plain text (to be emailed). Throws 429 CODE_COOLDOWN when asked again within 60 seconds. */
    @Transactional
    public String issue(UUID accountId, OneTimeCodePurpose purpose) {
        return issueIfAllowed(accountId, purpose).orElseThrow(() -> new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "CODE_COOLDOWN", "A code was sent a moment ago. Wait a minute before asking for a new one.", RESEND_COOLDOWN.toSeconds()));
    }

    /** Like {@link #issue} but returns empty during the cooldown (for flows that must answer the same either way). */
    @Transactional
    public Optional<String> issueIfAllowed(UUID accountId, OneTimeCodePurpose purpose) {
        Instant now = clock.instant();
        Optional<OneTimeCodeEntity> latest = codes.findFirstByAccount_IdAndPurposeOrderByCreatedAtDesc(accountId, purpose);
        if (latest.isPresent() && latest.get().getCreatedAt().plus(RESEND_COOLDOWN).isAfter(now)) {
            return Optional.empty();
        }
        codes.killUnused(accountId, purpose, now);
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        OneTimeCodeEntity entity = new OneTimeCodeEntity();
        entity.setAccount(accounts.getReferenceById(accountId));
        entity.setPurpose(purpose);
        entity.setCodeHash(hash(accountId, purpose, code));
        entity.setExpiresAt(now.plus(TTL));
        codes.save(entity);
        return Optional.of(code);
    }

    /**
     * Checks a code WITHOUT using it. A wrong code counts as a failed attempt (5 kill the code). All failures give
     * the same error, so a caller cannot tell "wrong", "expired", "used" or "no code" apart.
     * Must run inside a transaction that does not roll back on {@link ApiException}, so the failed attempt is saved.
     * Call {@link #consume} when the protected action is done.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public OneTimeCodeEntity check(UUID accountId, OneTimeCodePurpose purpose, String code) {
        OneTimeCodeEntity entity = codes.findFirstByAccount_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(accountId, purpose)
                .orElseThrow(OneTimeCodeService::invalid);
        if (!entity.getExpiresAt().isAfter(clock.instant()) || entity.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            throw invalid();
        }
        if (!TokenHasher.equal(hash(accountId, purpose, code), entity.getCodeHash())) {
            entity.setFailedAttempts(entity.getFailedAttempts() + 1);
            throw invalid();
        }
        return entity;
    }

    /** Marks a checked code as used. */
    public void consume(OneTimeCodeEntity entity) {
        entity.setUsedAt(clock.instant());
    }

    private String hash(UUID accountId, OneTimeCodePurpose purpose, String code) {
        // Bound to the account and the purpose, so a code can never be replayed for another account or purpose.
        return hasher.hash("code:" + purpose.name(), accountId + ":" + code);
    }

    static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OR_EXPIRED_CODE", "The code is wrong or has expired.");
    }
}
