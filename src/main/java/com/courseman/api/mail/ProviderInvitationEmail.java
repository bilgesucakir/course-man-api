package com.courseman.api.mail;

import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import java.util.UUID;

/**
 * An invitation to manage a provider. {@code toEmail} and {@code token} are used only to deliver; neither is ever
 * logged by the app (the logging sender of the local profile prints the token on purpose, never the address).
 */
public record ProviderInvitationEmail(UUID providerId, String toEmail, String providerName, ProviderMemberRole role, String token, int validDays) {

    @Override
    public String toString() {
        return "ProviderInvitationEmail[providerId=" + providerId + ", role=" + role + "]";
    }
}
