package com.kursbul.api.mail;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import java.time.Instant;
import java.util.UUID;

/**
 * A short notice about an application (or a chat message). Never carries health data, the applicant's name or any free text
 * of the provider. {@code toEmail} is used only to deliver; it is never logged. The tryout fields are set only for
 * {@link Kind#TRYOUT_INVITE}. {@code language} is the language of the recipient's account.
 */
public record ApplicationNoticeEmail(UUID accountId, String toEmail, Kind kind, String courseName, Instant tryoutAt, String tryoutPlace,
                                     AccountLanguage language) {

    /** What happened. The first five go to the applying account, NEW_APPLICATION to the provider's managers. */
    public enum Kind {
        SUBMITTED,
        IN_REVIEW,
        TRYOUT_INVITE,
        ACCEPTED,
        REJECTED,
        REMOVED,
        NEW_APPLICATION,
        /** A new chat message (doc 21). Sent to the other side only when it had no unread message notice for the thread; carries no text, no name, no course. */
        NEW_MESSAGE
    }

    @Override
    public String toString() {
        return "ApplicationNoticeEmail[accountId=" + accountId + ", kind=" + kind + "]";
    }
}
