package com.courseman.api.support;

import com.courseman.api.entity.account.enums.OneTimeCodePurpose;
import com.courseman.api.mail.CodeEmail;
import com.courseman.api.mail.EmailSender;
import com.courseman.api.mail.ProviderInvitationEmail;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Test EmailSender: keeps every email in memory so tests can read the codes. Nothing leaves the JVM. */
public class CapturingEmailSender implements EmailSender {

    private final List<CodeEmail> sent = new CopyOnWriteArrayList<>();

    @Override
    public void sendCode(CodeEmail email) {
        sent.add(email);
    }

    public Optional<String> lastCode(String email, OneTimeCodePurpose purpose) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            CodeEmail e = sent.get(i);
            if (e.toEmail().equalsIgnoreCase(email) && e.purpose() == purpose) {
                return Optional.of(e.code());
            }
        }
        return Optional.empty();
    }

    private final List<ProviderInvitationEmail> invitations = new CopyOnWriteArrayList<>();

    @Override
    public void sendProviderInvitation(ProviderInvitationEmail email) {
        invitations.add(email);
    }

    /** The raw token of the last invitation sent to this address. */
    public Optional<String> lastInvitationToken(String email) {
        for (int i = invitations.size() - 1; i >= 0; i--) {
            if (invitations.get(i).toEmail().equalsIgnoreCase(email)) {
                return Optional.of(invitations.get(i).token());
            }
        }
        return Optional.empty();
    }

    public long invitationCount(String email) {
        return invitations.stream().filter(e -> e.toEmail().equalsIgnoreCase(email)).count();
    }

    public long count(String email, OneTimeCodePurpose purpose) {
        return sent.stream().filter(e -> e.toEmail().equalsIgnoreCase(email) && e.purpose() == purpose).count();
    }
}
