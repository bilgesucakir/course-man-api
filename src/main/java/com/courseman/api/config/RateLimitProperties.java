package com.courseman.api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Rate limit settings ({@code courseman.rate-limit.*}). In memory, per instance. See docs/13-auth.md. */
@ConfigurationProperties("courseman.rate-limit")
public record RateLimitProperties(
        @DefaultValue("20") int loginPerIp,
        @DefaultValue("10") int loginPerAccount,
        @DefaultValue("15m") Duration loginWindow,
        @DefaultValue("30") int codeAttemptPerIp,
        @DefaultValue("10") int codeAttemptPerAccount,
        @DefaultValue("15m") Duration codeAttemptWindow,
        @DefaultValue("10") int resendPerIp,
        @DefaultValue("5") int resendPerAccount,
        @DefaultValue("1h") Duration resendWindow,
        @DefaultValue("10") int resetRequestPerIp,
        @DefaultValue("5") int resetRequestPerAccount,
        @DefaultValue("1h") Duration resetRequestWindow,
        @DefaultValue("10") int registerPerIp,
        @DefaultValue("1h") Duration registerWindow,
        @DefaultValue("120") int refreshPerIp,
        @DefaultValue("1m") Duration refreshWindow,
        @DefaultValue("3") int hashConcurrency,
        @DefaultValue("300ms") Duration hashWait,
        @DefaultValue("100000") int maxTrackedKeys) {
}
