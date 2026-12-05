package com.kursbul.api.mail;

import java.time.YearMonth;
import java.util.UUID;

/**
 * The monthly summary report for a provider's owner (doc 24). Carries the finished PDF as an attachment. {@code toEmail}
 * and the bytes are used only to deliver; neither is ever logged (the logging sender writes the size only).
 */
public record MonthlySummaryEmail(UUID providerId, String toEmail, YearMonth month, String fileName, byte[] pdf) {

    public static final String PDF_CONTENT_TYPE = "application/pdf";

    @Override
    public String toString() {
        return "MonthlySummaryEmail[providerId=" + providerId + ", month=" + month + "]";
    }
}
