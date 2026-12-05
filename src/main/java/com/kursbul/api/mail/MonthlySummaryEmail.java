package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import java.time.YearMonth;
import java.util.UUID;

/**
 * The monthly summary report for a provider's owner (doc 24). Carries the finished PDF as an attachment. {@code toEmail}
 * and the bytes are used only to deliver; neither is ever logged (the logging sender writes the size only). {@code language}
 * is the language of this owner's account (it changes the mail text, not the PDF).
 */
public record MonthlySummaryEmail(UUID providerId, String toEmail, YearMonth month, String fileName, byte[] pdf, AccountLanguage language) {

    public static final String PDF_CONTENT_TYPE = "application/pdf";

    @Override
    public String toString() {
        return "MonthlySummaryEmail[providerId=" + providerId + ", month=" + month + "]";
    }
}
