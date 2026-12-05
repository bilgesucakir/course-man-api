package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import com.kursbul.api.entity.account.enums.OneTimeCodePurpose;
import java.util.UUID;

/**
 * A one-time code email. {@code toEmail} is used only to deliver; it is never logged. {@code language} is the language of the
 * recipient's account; null means Turkish and English together (the sign-up code of a new account whose language was never chosen).
 */
public record CodeEmail(UUID accountId, String toEmail, OneTimeCodePurpose purpose, String code, AccountLanguage language) {

    @Override
    public String toString() {
        return "CodeEmail[accountId=" + accountId + ", purpose=" + purpose + "]";
    }
}
