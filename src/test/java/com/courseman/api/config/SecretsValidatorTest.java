package com.courseman.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class SecretsValidatorTest {

    private static final String DEV_JWT = "ZGV2LW9ubHktand0LXNlY3JldC1OT1QtRk9SLVBST0QtMDAwMQ==";
    private static final String DEV_PEPPER = "ZGV2LW9ubHktdG9rZW4tcGVwcGVyLU5PVC1GT1ItUFJPRC0wMQ==";
    private static final String DEV_ENC = "ZGV2LW9ubHktZW5jLWtleS0zMi1ieXRlcy1sb25nISE=";

    private static String b64(int bytes, int fill) {
        byte[] b = new byte[bytes];
        java.util.Arrays.fill(b, (byte) fill);
        return Base64.getEncoder().encodeToString(b);
    }

    private static SecurityProperties props(String jwt, String pepper, String enc, List<String> cors) {
        return new SecurityProperties(jwt, pepper, enc, cors, Duration.ofMinutes(15), Duration.ofDays(30));
    }

    private static final SecurityProperties GOOD = props(b64(32, 1), b64(32, 2), b64(32, 3), List.of("https://app.example.test"));
    private static final MailProperties MAIL = new MailProperties("no-reply@example.test");

    @Test
    void goodProdSettingsPass() {
        assertThatCode(() -> SecretsValidator.validate(GOOD, MAIL, "smtp.example.test", true, false)).doesNotThrowAnyException();
    }

    @Test
    void prodRefusesMissingSecrets() {
        assertThatThrownBy(() -> SecretsValidator.validate(props(null, "", "  ", List.of()), MAIL, "smtp.example.test", true, false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET is missing").hasMessageContaining("TOKEN_PEPPER is missing")
                .hasMessageContaining("ENCRYPTION_KEY is missing");
    }

    @Test
    void prodRefusesShortOrInvalidSecrets() {
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(31, 1), b64(32, 2), b64(32, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("JWT_SECRET must be at least 32 bytes");
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(31, 2), b64(32, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("TOKEN_PEPPER must be at least 32 bytes");
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(32, 2), b64(31, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("ENCRYPTION_KEY must be exactly 32 bytes");
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(48, 2), b64(33, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("ENCRYPTION_KEY must be exactly 32 bytes");
        assertThatThrownBy(() -> SecretsValidator.validate(props("not base64 !!", b64(32, 2), b64(32, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("JWT_SECRET is not valid Base64");
    }

    @Test
    void prodRefusesEveryKnownDevelopmentValue() {
        assertThat(SecretsValidator.KNOWN_DEV_VALUES).containsExactlyInAnyOrder(DEV_JWT, DEV_PEPPER, DEV_ENC);
        for (String dev : SecretsValidator.KNOWN_DEV_VALUES) {
            assertThatThrownBy(() -> SecretsValidator.validate(props(dev, b64(32, 2), b64(32, 3), List.of()), MAIL, "h", true, false))
                    .hasMessageContaining("known development value");
            assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), dev, b64(32, 3), List.of()), MAIL, "h", true, false))
                    .hasMessageContaining("known development value");
            assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(32, 2), dev, List.of()), MAIL, "h", true, false))
                    .hasMessageContaining("known development value");
        }
    }

    @Test
    void secretsMustDifferFromEachOther() {
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(32, 1), b64(32, 3), List.of()), MAIL, "h", true, false))
                .hasMessageContaining("must be different");
    }

    @Test
    void prodNeedsMailAndNoWildcardCors() {
        assertThatThrownBy(() -> SecretsValidator.validate(GOOD, MAIL, "", true, false)).hasMessageContaining("MAIL_HOST");
        assertThatThrownBy(() -> SecretsValidator.validate(GOOD, new MailProperties(""), "h", true, false)).hasMessageContaining("MAIL_FROM");
        assertThatThrownBy(() -> SecretsValidator.validate(props(b64(32, 1), b64(32, 2), b64(32, 3), List.of("*")), MAIL, "h", true, false))
                .hasMessageContaining("CORS_ALLOWED_ORIGINS");
    }

    @Test
    void errorMessagesNeverContainSecretValues() {
        String secret = b64(31, 9);
        assertThatThrownBy(() -> SecretsValidator.validate(props(secret, b64(32, 2), b64(32, 3), List.of()), MAIL, "h", true, false))
                .satisfies(e -> assertThat(e.getMessage()).doesNotContain(secret));
    }

    @Test
    void devValuesAreAcceptedOnlyWhenAllowed() {
        SecurityProperties devProps = props(DEV_JWT, DEV_PEPPER, DEV_ENC, List.of());
        assertThatCode(() -> SecretsValidator.validate(devProps, new MailProperties(null), "", false, true)).doesNotThrowAnyException();
        assertThatThrownBy(() -> SecretsValidator.validate(devProps, new MailProperties(null), "", false, false))
                .hasMessageContaining("known development value");
    }

    @Test
    void appSecretsRefusesToStartOnProdWithDevSecretsAndAcceptsThemOnLocal() {
        SecurityProperties devProps = props(DEV_JWT, DEV_PEPPER, DEV_ENC, List.of());
        MockEnvironment prod = new MockEnvironment();
        prod.setActiveProfiles("prod");
        assertThatThrownBy(() -> new AppSecrets(devProps, MAIL, prod, "smtp.example.test")).isInstanceOf(IllegalStateException.class);
        // Even if someone activates both profiles, prod wins.
        MockEnvironment both = new MockEnvironment();
        both.setActiveProfiles("prod", "local");
        assertThatThrownBy(() -> new AppSecrets(devProps, MAIL, both, "smtp.example.test")).isInstanceOf(IllegalStateException.class);
        MockEnvironment local = new MockEnvironment();
        local.setActiveProfiles("local");
        assertThatCode(() -> new AppSecrets(devProps, MAIL, local, "")).doesNotThrowAnyException();
        // No profile at all: dev values are not accepted either.
        assertThatThrownBy(() -> new AppSecrets(devProps, MAIL, new MockEnvironment(), "")).isInstanceOf(IllegalStateException.class);
    }
}
