package com.courseman.api.mail;

/**
 * Sends the emails of the auth flows. The implementation is chosen by configuration: SMTP when MAIL_HOST is set,
 * otherwise a logging sender on the {@code local} / {@code test} profiles. The mail provider is picked at deploy time.
 */
public interface EmailSender {

    /** Sends a one-time code. Throws a runtime exception when the mail could not be handed over. */
    void sendCode(CodeEmail email);

    /** Sends a manager invitation with the raw invitation token. Throws a runtime exception when the mail could not be handed over. */
    void sendProviderInvitation(ProviderInvitationEmail email);
}
