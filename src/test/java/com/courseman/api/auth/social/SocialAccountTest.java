package com.courseman.api.auth.social;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.courseman.api.support.SocialTestBase;
import com.courseman.api.support.SocialTokens;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Linking, unlinking, Apple revocation on deletion, Apple notifications and deletion re-authentication. */
class SocialAccountTest extends SocialTestBase {

    private String identitiesUrl(String accountId) {
        return "/api/v1/accounts/" + accountId + "/identities";
    }

    // ---- linking ----

    @Test
    void linkListAndUnlinkGoogle() throws Exception {
        String body = registerVerifyAndLogin(uniqueEmail());
        String id = read(body, "$.accountId");
        String access = read(body, "$.accessToken");
        String sub = sub();

        mvc.perform(authed(postJson(identitiesUrl(id) + "/google", json("idToken", SocialTokens.google(sub, uniqueEmail()).sign())), access))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.method").value("GOOGLE"));
        String json = mvc.perform(authed(getReq(identitiesUrl(id)), access)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2)).andReturn().getResponse().getContentAsString();
        assertThat(json).doesNotContain("passwordHash").doesNotContain("subject").doesNotContain(sub).doesNotContain("$argon");
        String googleIdentityId = read(json, "$[?(@.method=='GOOGLE')].id").replaceAll("[\\[\\]\"]", "");

        // A second Google account on the same Courseman account is refused.
        mvc.perform(authed(postJson(identitiesUrl(id) + "/google", json("idToken", SocialTokens.google(sub(), uniqueEmail()).sign())), access))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("METHOD_ALREADY_LINKED"));

        mvc.perform(authed(deleteJson(identitiesUrl(id) + "/" + googleIdentityId, "{}"), access)).andExpect(status().isNoContent());
        mvc.perform(authed(getReq(identitiesUrl(id)), access)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void identityOfAnotherAccountCannotBeLinked() throws Exception {
        String sub = sub();
        googleSignUp(sub, uniqueEmail());
        String body = registerVerifyAndLogin(uniqueEmail());
        mvc.perform(authed(postJson(identitiesUrl(read(body, "$.accountId")) + "/google", json("idToken", SocialTokens.google(sub, uniqueEmail()).sign())),
                        read(body, "$.accessToken")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("IDENTITY_IN_USE"));
    }

    @Test
    void identityEndpointsAreForTheOwnerOnly() throws Exception {
        String a = registerVerifyAndLogin(uniqueEmail());
        String b = registerVerifyAndLogin(uniqueEmail());
        mvc.perform(authed(getReq(identitiesUrl(read(a, "$.accountId"))), read(b, "$.accessToken"))).andExpect(status().isForbidden());
        mvc.perform(authed(postJson(identitiesUrl(read(a, "$.accountId")) + "/google", json("idToken", SocialTokens.google(sub(), uniqueEmail()).sign())),
                read(b, "$.accessToken"))).andExpect(status().isForbidden());
        mvc.perform(getReq(identitiesUrl(read(a, "$.accountId")))).andExpect(status().isUnauthorized());
        // Someone else's identity id (or any unknown id) is a 404 on your own account.
        String otherIdentity = jdbc.queryForObject("select id::text from auth_identity where account_id = ?::uuid", String.class, read(a, "$.accountId"));
        mvc.perform(authed(deleteJson(identitiesUrl(read(b, "$.accountId")) + "/" + otherIdentity, "{}"), read(b, "$.accessToken")))
                .andExpect(status().isNotFound());
    }

    @Test
    void theOnlyLoginMethodCannotBeUnlinked() throws Exception {
        String session = googleSignUp(sub(), uniqueEmail());
        String id = read(session, "$.accountId");
        String access = read(session, "$.accessToken");
        String identityId = jdbc.queryForObject("select id::text from auth_identity where account_id = ?::uuid", String.class, id);
        mvc.perform(authed(deleteJson(identitiesUrl(id) + "/" + identityId, "{}"), access))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_LOGIN_METHOD"));
        assertThat(jdbc.queryForObject("select count(*) from auth_identity where account_id = ?::uuid", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void unlinkingAppleRevokesItsToken() throws Exception {
        appleClient.refreshTokenByCode.put("code-9", "apple-refresh-9");
        String email = uniqueEmail();
        String body = registerVerifyAndLogin(email);
        String id = read(body, "$.accountId");
        String access = read(body, "$.accessToken");
        mvc.perform(authed(postJson(identitiesUrl(id) + "/apple", json("identityToken", SocialTokens.apple(sub(), email, "nn").sign(),
                "rawNonce", "nn", "authorizationCode", "code-9")), access)).andExpect(status().isCreated());
        String appleIdentity = jdbc.queryForObject("select id::text from auth_identity where account_id = ?::uuid and method = 'APPLE'", String.class, id);
        mvc.perform(authed(deleteJson(identitiesUrl(id) + "/" + appleIdentity, "{}"), access)).andExpect(status().isNoContent());
        assertThat(appleClient.revoked).containsExactly(SocialTokens.APPLE_CLIENT + "|apple-refresh-9");
    }

    // ---- deletion ----

    @Test
    void deletingAnAccountRevokesTheAppleToken() throws Exception {
        appleClient.refreshTokenByCode.put("code-d", "apple-refresh-d");
        String sub = sub();
        String session = appleSignUp(sub, uniqueEmail(), "n1", "code-d");
        String id = read(session, "$.accountId");
        String token = SocialTokens.apple(sub, null, "n2").sign();
        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("appleIdentityToken", token, "rawNonce", "n2")), read(session, "$.accessToken")))
                .andExpect(status().isNoContent());
        assertThat(appleClient.revoked).containsExactly(SocialTokens.APPLE_CLIENT + "|apple-refresh-d");
        assertThat(accountCount(id)).isZero();
    }

    @Test
    void deletionHappensEvenWhenAppleRevocationFails() throws Exception {
        appleClient.refreshTokenByCode.put("code-f", "apple-refresh-f");
        String sub = sub();
        String session = appleSignUp(sub, uniqueEmail(), "n1", "code-f");
        String id = read(session, "$.accountId");
        appleClient.failRevoke = true;
        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("appleIdentityToken", SocialTokens.apple(sub, null, "n2").sign(), "rawNonce", "n2")),
                read(session, "$.accessToken"))).andExpect(status().isNoContent());
        assertThat(accountCount(id)).isZero();
        assertThat(appleClient.revoked).isEmpty();
    }

    @Test
    void deletionAcceptsAFreshGoogleTokenOnly() throws Exception {
        String sub = sub();
        String session = googleSignUp(sub, uniqueEmail());
        String id = read(session, "$.accountId");
        String access = read(session, "$.accessToken");

        String old = SocialTokens.google(sub, uniqueEmail()).iat(Instant.now().minusSeconds(600)).exp(Instant.now().plusSeconds(3000)).sign();
        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("googleIdToken", old)), access))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("REAUTHENTICATION_FAILED"));
        // A fresh token of somebody else's identity does not count either.
        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("googleIdToken", SocialTokens.google(sub(), uniqueEmail()).sign())), access))
                .andExpect(status().isForbidden());
        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("googleIdToken", SocialTokens.google(sub, uniqueEmail()).sign(SocialTokens.OTHER_KEYS))), access))
                .andExpect(status().isForbidden());
        assertThat(accountCount(id)).isEqualTo(1);

        mvc.perform(authed(deleteJson("/api/v1/accounts/" + id, json("googleIdToken", SocialTokens.google(sub, uniqueEmail()).sign())), access))
                .andExpect(status().isNoContent());
        assertThat(accountCount(id)).isZero();
    }

    // ---- Apple notifications ----

    @Test
    void consentRevokedRemovesTheIdentityAndEndsTheSessions() throws Exception {
        String sub = sub();
        String session = appleSignUp(sub, uniqueEmail(), "n1", null);
        String id = read(session, "$.accountId");
        String access = read(session, "$.accessToken");
        mvc.perform(authed(getReq("/api/v1/accounts/" + id), access)).andExpect(status().isOk());

        mvc.perform(postJson("/api/v1/auth/apple/notifications", notification(sub, "consent-revoked"))).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select count(*) from auth_identity where account_id = ?::uuid", Integer.class, id)).isZero();
        assertThat(accountCount(id)).isEqualTo(1);
        mvc.perform(authed(getReq("/api/v1/accounts/" + id), access)).andExpect(status().isUnauthorized());
        // The refresh token is dead too, and the notification is idempotent.
        mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", read(session, "$.refreshToken")))).andExpect(status().isUnauthorized());
        mvc.perform(postJson("/api/v1/auth/apple/notifications", notification(sub, "consent-revoked"))).andExpect(status().isOk());
    }

    @Test
    void accountDeleteNotificationDoesNotDeleteTheAccountButEmailEventsDoNothing() throws Exception {
        String sub = sub();
        String session = appleSignUp(sub, uniqueEmail(), "n1", null);
        String id = read(session, "$.accountId");
        mvc.perform(postJson("/api/v1/auth/apple/notifications", notification(sub, "email-disabled"))).andExpect(status().isOk());
        mvc.perform(postJson("/api/v1/auth/apple/notifications", notification(sub, "email-enabled"))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from auth_identity where account_id = ?::uuid", Integer.class, id)).isEqualTo(1);
        mvc.perform(postJson("/api/v1/auth/apple/notifications", notification(sub, "account-delete"))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from auth_identity where account_id = ?::uuid", Integer.class, id)).isZero();
        assertThat(accountCount(id)).isEqualTo(1);
    }

    @Test
    void invalidNotificationsAreRejectedWith400() throws Exception {
        String sub = sub();
        String events = "{\"type\":\"consent-revoked\",\"sub\":\"" + sub + "\"}";
        mvc.perform(postJson("/api/v1/auth/apple/notifications", json("payload", "garbage"))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_NOTIFICATION"));
        mvc.perform(postJson("/api/v1/auth/apple/notifications", json("payload",
                SocialTokens.apple(sub, null, "x").without("nonce").claim("events", events).sign(SocialTokens.OTHER_KEYS)))).andExpect(status().isBadRequest());
        mvc.perform(postJson("/api/v1/auth/apple/notifications", json("payload",
                SocialTokens.apple(sub, null, "x").aud("not-ours").without("nonce").claim("events", events).sign()))).andExpect(status().isBadRequest());
        mvc.perform(postJson("/api/v1/auth/apple/notifications", json("payload",
                SocialTokens.apple(sub, null, "x").without("nonce").claim("events", "not json").sign()))).andExpect(status().isBadRequest());
    }

    private String notification(String sub, String type) {
        String events = "{\"type\":\"" + type + "\",\"sub\":\"" + sub + "\",\"event_time\":1700000000}";
        return json("payload", SocialTokens.apple(sub, null, "x").without("nonce").claim("events", events).sign());
    }

    private int accountCount(String id) {
        return jdbc.queryForObject("select count(*) from account where id = ?::uuid", Integer.class, id);
    }
}
