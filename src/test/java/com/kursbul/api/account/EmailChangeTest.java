package com.kursbul.api.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kursbul.api.entity.account.enums.OneTimeCodePurpose;
import com.kursbul.api.support.SocialTestBase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Changing the email address (doc 13): re-authentication, the code to the new address, anti-enumeration, sessions, identities. */
class EmailChangeTest extends SocialTestBase {

    private static String id(String loginBody) {
        return read(loginBody, "$.accountId");
    }

    private static String access(String loginBody) {
        return read(loginBody, "$.accessToken");
    }

    private String url(String body, String tail) {
        return "/api/v1/accounts/" + id(body) + "/email-change" + tail;
    }

    private void ask(String body, String newEmail, String password, int status) throws Exception {
        mvc.perform(authed(postJson(url(body, ""), json("newEmail", newEmail, "currentPassword", password)), access(body)))
                .andExpect(status().is(status));
    }

    private int confirmStatus(String body, String code) throws Exception {
        return mvc.perform(authed(postJson(url(body, "/confirm"), json("code", code)), access(body))).andReturn().getResponse().getStatus();
    }

    @Test
    void happyPathChangesAndVerifiesTheEmailEndsOtherSessionsAndNoticesTheOldAddress() throws Exception {
        String oldEmail = uniqueEmail();
        String newEmail = uniqueEmail();
        String first = registerVerifyAndLogin(oldEmail);
        String other = login(oldEmail, PASSWORD).getResponse().getContentAsString(); // a second device

        ask(first, newEmail, PASSWORD, 202);
        String code = mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW).orElseThrow();
        assertThat(code).matches("\\d{6}");
        // The email is not changed before the confirmation.
        assertThat(jdbc.queryForObject("select email::text from account where id = ?::uuid", String.class, id(first))).isEqualTo(oldEmail);

        assertThat(confirmStatus(first, code)).isEqualTo(204);

        assertThat(jdbc.queryForObject("select email::text from account where id = ?::uuid", String.class, id(first))).isEqualTo(newEmail);
        assertThat(jdbc.queryForObject("select email_verified_at is not null from account where id = ?::uuid", Boolean.class, id(first))).isTrue();
        assertThat(jdbc.queryForObject("select subject from auth_identity where account_id = ?::uuid and method = 'EMAIL_PASSWORD'", String.class, id(first))).isEqualTo(newEmail);
        // The new address logs in, the old one does not.
        assertThat(login(newEmail, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(oldEmail, PASSWORD).getResponse().getStatus()).isEqualTo(401);
        // The old address was told, with the new one masked.
        assertThat(mail.emailChangedNotices(oldEmail)).hasSize(1);
        String masked = mail.emailChangedNotices(oldEmail).get(0).maskedNewEmail();
        assertThat(masked).contains("***").isNotEqualTo(newEmail);
        // The other device's session is gone; the current one can still refresh.
        mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", read(other, "$.refreshToken")))).andExpect(status().isUnauthorized());
        mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", read(first, "$.refreshToken")))).andExpect(status().isOk());
        // The code is used up, and the log holds ids only.
        assertThat(confirmStatus(first, code)).isIn(400, 401);
        String details = jdbc.queryForObject("select coalesce(details::text, '') from activity_log where action = 'ACCOUNT_EMAIL_CHANGED' and target_id = ?::uuid",
                String.class, id(first));
        assertThat(details).doesNotContain("@");
    }

    @Test
    void theOldAddressCanRegisterAgainAfterTheChange() throws Exception {
        String oldEmail = uniqueEmail();
        String newEmail = uniqueEmail();
        String body = registerVerifyAndLogin(oldEmail);
        ask(body, newEmail, PASSWORD, 202);
        assertThat(confirmStatus(body, mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW).orElseThrow())).isEqualTo(204);
        mvc.perform(postJson("/api/v1/auth/register", registerBody(oldEmail, PASSWORD))).andExpect(status().isAccepted());
        assertThat(jdbc.queryForObject("select count(*) from account where email = ?::citext", Integer.class, oldEmail)).isEqualTo(1);
    }

    @Test
    void aWrongOrMissingPasswordIsRefusedAndNothingIsSent() throws Exception {
        String body = registerVerifyAndLogin(uniqueEmail());
        String newEmail = uniqueEmail();
        ask(body, newEmail, "WrongPassword123", 403);
        mvc.perform(authed(postJson(url(body, ""), json("newEmail", newEmail)), access(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REAUTHENTICATION_REQUIRED"));
        assertThat(mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW)).isEmpty();
    }

    @Test
    void aFreeAndATakenAddressGetTheSameAnswerButOnlyTheFreeOneGetsMail() throws Exception {
        String takenEmail = uniqueEmail();
        register(takenEmail, PASSWORD);
        String freeEmail = uniqueEmail();

        String a = registerVerifyAndLogin(uniqueEmail());
        String b = registerVerifyAndLogin(uniqueEmail());
        MvcResult free = mvc.perform(authed(postJson(url(a, ""), json("newEmail", freeEmail, "currentPassword", PASSWORD)), access(a))).andReturn();
        MvcResult taken = mvc.perform(authed(postJson(url(b, ""), json("newEmail", takenEmail, "currentPassword", PASSWORD)), access(b))).andReturn();

        assertThat(taken.getResponse().getStatus()).isEqualTo(free.getResponse().getStatus()).isEqualTo(202);
        assertThat(taken.getResponse().getContentAsString()).isEqualTo(free.getResponse().getContentAsString());
        assertThat(mail.lastCode(freeEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW)).isPresent();
        assertThat(mail.lastCode(takenEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW)).isEmpty();
        // A second try inside the cooldown answers the same for both.
        int freeAgain = mvc.perform(authed(postJson(url(a, ""), json("newEmail", freeEmail, "currentPassword", PASSWORD)), access(a))).andReturn().getResponse().getStatus();
        int takenAgain = mvc.perform(authed(postJson(url(b, ""), json("newEmail", takenEmail, "currentPassword", PASSWORD)), access(b))).andReturn().getResponse().getStatus();
        assertThat(takenAgain).isEqualTo(freeAgain).isEqualTo(429);
        // Guessing the code of a taken address fails with the generic error and never changes the email.
        assertThat(confirmStatus(b, "123456")).isEqualTo(400);
        assertThat(jdbc.queryForObject("select count(*) from account where email = ?::citext", Integer.class, takenEmail)).isEqualTo(1);
    }

    @Test
    void anAddressTakenBetweenTheRequestAndTheConfirmationIsRefusedWithTheGenericError() throws Exception {
        String body = registerVerifyAndLogin(uniqueEmail());
        String newEmail = uniqueEmail();
        ask(body, newEmail, PASSWORD, 202);
        String code = mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW).orElseThrow();
        register(newEmail, PASSWORD); // someone else registers it first
        mvc.perform(authed(postJson(url(body, "/confirm"), json("code", code)), access(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_OR_EXPIRED_CODE"));
        assertThat(jdbc.queryForObject("select email::text from account where id = ?::uuid", String.class, id(body))).isNotEqualTo(newEmail);
    }

    @Test
    void theCodeBelongsToTheAccountThatAskedForIt() throws Exception {
        String a = registerVerifyAndLogin(uniqueEmail());
        String b = registerVerifyAndLogin(uniqueEmail());
        String newEmail = uniqueEmail();
        ask(a, newEmail, PASSWORD, 202);
        String code = mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW).orElseThrow();
        assertThat(confirmStatus(b, code)).isEqualTo(400);
        assertThat(jdbc.queryForObject("select count(*) from account where email = ?::citext", Integer.class, newEmail)).isZero();
    }

    @Test
    void anAccountWithoutAPasswordConfirmsWithACodeSentToTheCurrentAddressAndKeepsItsGoogleIdentity() throws Exception {
        String oldEmail = uniqueEmail();
        String newEmail = uniqueEmail();
        String body = googleSignUp(sub(), oldEmail);
        // The password route is not for this account.
        mvc.perform(authed(postJson(url(body, ""), json("newEmail", newEmail, "currentPassword", PASSWORD)), access(body)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REAUTHENTICATION_REQUIRED"));

        mvc.perform(authed(postJson(url(body, "/code"), "{}"), access(body))).andExpect(status().isAccepted());
        String oldCode = mail.lastCode(oldEmail, OneTimeCodePurpose.EMAIL_CHANGE_OLD).orElseThrow();
        // A wrong code does not pass.
        mvc.perform(authed(postJson(url(body, ""), json("newEmail", newEmail, "code", "000000")), access(body))).andExpect(status().is4xxClientError());
        assertThat(mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW)).isEmpty();
        mvc.perform(authed(postJson(url(body, ""), json("newEmail", newEmail, "code", oldCode)), access(body))).andExpect(status().isAccepted());
        assertThat(confirmStatus(body, mail.lastCode(newEmail, OneTimeCodePurpose.EMAIL_CHANGE_NEW).orElseThrow())).isEqualTo(204);

        assertThat(jdbc.queryForObject("select email::text from account where id = ?::uuid", String.class, id(body))).isEqualTo(newEmail);
        assertThat(jdbc.queryForObject("select count(*) from auth_identity where account_id = ?::uuid and method = 'GOOGLE'", Integer.class, id(body))).isEqualTo(1);
    }

    @Test
    void anAccountWithAPasswordCannotAskForTheCurrentAddressCode() throws Exception {
        String body = registerVerifyAndLogin(uniqueEmail());
        mvc.perform(authed(postJson(url(body, "/code"), "{}"), access(body)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PASSWORD_REAUTH_REQUIRED"));
    }

    @Test
    void anUnverifiedAccountCannotChangeItsEmailAndBadInputIs400() throws Exception {
        String unverified = registerAndLogin(uniqueEmail());
        ask(unverified, uniqueEmail(), PASSWORD, 403);

        String body = registerVerifyAndLogin(uniqueEmail());
        ask(body, "not-an-email", PASSWORD, 400);
        mvc.perform(authed(postJson(url(body, "/confirm"), json("code", "12")), access(body))).andExpect(status().isBadRequest());
    }

    @Test
    void anotherAccountsIdIsForbidden() throws Exception {
        String a = registerVerifyAndLogin(uniqueEmail());
        String b = registerVerifyAndLogin(uniqueEmail());
        mvc.perform(authed(postJson("/api/v1/accounts/" + id(b) + "/email-change", json("newEmail", uniqueEmail(), "currentPassword", PASSWORD)), access(a)))
                .andExpect(status().isForbidden());
        mvc.perform(postJson("/api/v1/accounts/" + UUID.randomUUID() + "/email-change/confirm", json("code", "123456"))).andExpect(status().isUnauthorized());
    }
}
