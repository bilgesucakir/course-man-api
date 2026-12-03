package com.kursbul.api.mail;

import com.kursbul.api.config.MailProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends through SMTP. Active when MAIL_HOST (spring.mail.host) is set. The provider is chosen at deploy time. */
@Component
@ConditionalOnExpression("!'${spring.mail.host:}'.trim().isEmpty()")
public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final MailProperties props;

    public SmtpEmailSender(JavaMailSender mailSender, MailProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Override
    public void sendCode(CodeEmail email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.from());
        message.setTo(email.toEmail());
        message.setSubject(EmailTemplates.subject(email.purpose()));
        message.setText(EmailTemplates.body(email.purpose(), email.code()));
        mailSender.send(message);
    }

    @Override
    public void sendProviderInvitation(ProviderInvitationEmail email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.from());
        message.setTo(email.toEmail());
        message.setSubject(EmailTemplates.invitationSubject());
        message.setText(EmailTemplates.invitationBody(email));
        mailSender.send(message);
    }

    @Override
    public void sendApplicationNotice(ApplicationNoticeEmail email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.from());
        message.setTo(email.toEmail());
        message.setSubject(EmailTemplates.applicationSubject(email));
        message.setText(EmailTemplates.applicationBody(email));
        mailSender.send(message);
    }
}
