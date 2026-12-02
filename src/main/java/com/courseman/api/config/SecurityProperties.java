package com.courseman.api.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Secrets and token settings ({@code courseman.security.*}). The secrets come from environment variables
 * (JWT_SECRET, TOKEN_PEPPER, ENCRYPTION_KEY), always Base64 encoded. See docs/13-auth.md.
 */
@ConfigurationProperties("courseman.security")
public record SecurityProperties(
        String jwtSecret,
        String tokenPepper,
        String encryptionKey,
        @DefaultValue("") List<String> corsAllowedOrigins,
        @DefaultValue("15m") Duration accessTokenTtl,
        @DefaultValue("30d") Duration refreshTokenTtl) {

    // Never print secrets: the record's own toString would list them.
    @Override
    public String toString() {
        return "SecurityProperties[secrets hidden]";
    }
}
