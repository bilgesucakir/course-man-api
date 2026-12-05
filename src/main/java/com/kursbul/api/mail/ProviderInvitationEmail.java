package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import com.kursbul.api.entity.provider.enums.ProviderMemberRole;
import java.util.UUID;

/**
 * An invitation to manage a provider. {@code toEmail} and {@code token} are used only to deliver; neither is ever
 * logged by the app (the logging sender of the local profile prints the token on purpose, never the address).
 * {@code language} is the language of the account with that address; null when there is none (Turkish and English together).
 */
public record ProviderInvitationEmail(UUID providerId, String toEmail, String providerName, ProviderMemberRole role, String token, int validDays,
                                      AccountLanguage language) {

    @Override
    public String toString() {
        return "ProviderInvitationEmail[providerId=" + providerId + ", role=" + role + "]";
    }
}
