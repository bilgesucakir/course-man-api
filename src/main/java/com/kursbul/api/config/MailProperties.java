package com.kursbul.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code kursbul.mail.*}. The SMTP connection itself uses Spring's {@code spring.mail.*} (MAIL_HOST, MAIL_PORT, ...). */
@ConfigurationProperties("kursbul.mail")
public record MailProperties(String from) {
}
