package com.courseman.api.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Google / Apple sign-in settings ({@code courseman.social.*}), from the environment. All optional: without client IDs
 * the matching endpoints answer 503 PROVIDER_NOT_CONFIGURED; without the Apple key the token exchange / revocation is
 * skipped. See docs/13-auth.md.
 */
@ConfigurationProperties("courseman.social")
public record SocialProperties(
        @DefaultValue("") List<String> googleClientIds,
        @DefaultValue("") List<String> appleClientIds,
        String appleTeamId,
        String appleKeyId,
        String applePrivateKey,
        String applePrivateKeyPath,
        @DefaultValue("10m") Duration signupTokenTtl,
        @DefaultValue("60s") Duration clockSkew) {

    public SocialProperties {
        googleClientIds = clean(googleClientIds);
        appleClientIds = clean(appleClientIds);
    }

    private static List<String> clean(List<String> ids) {
        return ids == null ? List.of() : ids.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    // Never print the private key.
    @Override
    public String toString() {
        return "SocialProperties[hidden]";
    }
}
