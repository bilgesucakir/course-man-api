package com.kursbul.api.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kursbul.api.config.MailProperties;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;

/** The SMTP sender builds a multipart mail with the PDF attached. No server, no network: the JavaMailSender is a mock. */
class SmtpMonthlySummaryTest {

    @Test
    void attachesThePdfAndWritesTheTurkishSubject() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        SmtpEmailSender smtp = new SmtpEmailSender(sender, new MailProperties("no-reply@example.test"));

        byte[] pdf = "%PDF-1.4 test".getBytes(StandardCharsets.ISO_8859_1);
        smtp.sendMonthlySummary(new MonthlySummaryEmail(UUID.randomUUID(), "owner@example.test", YearMonth.of(2026, 11), "ozet.pdf", pdf, com.kursbul.api.entity.account.enums.AccountLanguage.TR));

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(sent.capture());
        MimeMessage m = sent.getValue();
        m.saveChanges();
        assertThat(m.getSubject()).isEqualTo("Kursbul aylık özetiniz: Kasım 2026");
        assertThat(m.getAllRecipients()[0]).hasToString("owner@example.test");

        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        m.writeTo(raw);
        assertThat(raw.toString(StandardCharsets.ISO_8859_1)).contains("filename=ozet.pdf").contains("application/pdf");
        assertThat(m.getContent()).isInstanceOf(Multipart.class);
        Multipart parts = (Multipart) m.getContent();
        boolean attachment = false;
        for (int i = 0; i < countAll(parts); i++) {
            attachment |= Part.ATTACHMENT.equalsIgnoreCase(findPart(parts, i).getDisposition());
        }
        assertThat(attachment).isTrue();
    }

    private static int countAll(Multipart root) throws Exception {
        return root.getCount() + nestedCount(root);
    }

    private static int nestedCount(Multipart root) throws Exception {
        int n = 0;
        for (int i = 0; i < root.getCount(); i++) {
            if (root.getBodyPart(i).getContent() instanceof Multipart inner) {
                n += inner.getCount();
            }
        }
        return n;
    }

    /** Index into the flattened list of the root's parts followed by the parts of nested multiparts. */
    private static Part findPart(Multipart root, int index) throws Exception {
        java.util.List<Part> flat = new java.util.ArrayList<>();
        for (int i = 0; i < root.getCount(); i++) {
            flat.add(root.getBodyPart(i));
        }
        for (int i = 0; i < root.getCount(); i++) {
            if (root.getBodyPart(i).getContent() instanceof Multipart inner) {
                for (int j = 0; j < inner.getCount(); j++) {
                    flat.add(inner.getBodyPart(j));
                }
            }
        }
        return flat.get(index);
    }
}
