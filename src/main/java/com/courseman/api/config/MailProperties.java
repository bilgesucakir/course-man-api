package com.courseman.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code courseman.mail.*}. The SMTP connection itself uses Spring's {@code spring.mail.*} (MAIL_HOST, MAIL_PORT, ...). */
@ConfigurationProperties("courseman.mail")
public record MailProperties(String from) {
}
