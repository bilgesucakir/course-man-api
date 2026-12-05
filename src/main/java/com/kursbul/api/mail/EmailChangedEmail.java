package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import java.util.UUID;

/**
 * The notice to the OLD address after an email change. {@code toEmail} is used only to deliver; it is never logged.
 * {@code maskedNewEmail} is the new address with most of it hidden ({@link EmailTemplates#maskEmail}).
 */
public record EmailChangedEmail(UUID accountId, String toEmail, String maskedNewEmail, AccountLanguage language) {

    @Override
    public String toString() {
        return "EmailChangedEmail[accountId=" + accountId + "]";
    }
}
