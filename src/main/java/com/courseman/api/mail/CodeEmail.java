package com.courseman.api.mail;

import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import java.util.UUID;

/** A one-time code email. {@code toEmail} is used only to deliver; it is never logged. */
public record CodeEmail(UUID accountId, String toEmail, OneTimeCodePurpose purpose, String code) {

    @Override
    public String toString() {
        return "CodeEmail[accountId=" + accountId + ", purpose=" + purpose + "]";
    }
}
