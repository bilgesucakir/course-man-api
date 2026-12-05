package com.kursbul.api.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kursbul.api.support.AuthTestBase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Active sessions (doc 13): list with the current one marked, end one, and never somebody else's. */
class SessionsTest extends AuthTestBase {

    private String loginWith(String email, String label) throws Exception {
        MvcResult r = mvc.perform(postJson("/api/v1/auth/login", label == null ? json("email", email, "password", PASSWORD)
                : json("email", email, "password", PASSWORD, "deviceLabel", label))).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        return r.getResponse().getContentAsString();
    }

    /** A verified account whose sign-up sessions are ended, so a test counts only the sessions it opens. */
    private void verifiedWithoutSessions(String email) throws Exception {
        String body = registerVerifyAndLogin(email);
        jdbc.update("update refresh_token set revoked_at = now() where account_id = ?::uuid", read(body, "$.accountId"));
    }

    private static java.util.List<java.util.Map<String, Object>> rows(String json) {
        return com.jayway.jsonpath.JsonPath.read(json, "$");
    }

    private static String sessionId(String json, boolean current) {
        return rows(json).stream().filter(r -> current == (Boolean) r.get("current")).map(r -> (String) r.get("id")).findFirst().orElseThrow();
    }

    private static String labelOf(String json, boolean current) {
        return rows(json).stream().filter(r -> current == (Boolean) r.get("current")).map(r -> (String) r.get("deviceLabel")).findFirst().orElseThrow();
    }

    private String list(String body) throws Exception {
        String id = read(body, "$.accountId");
        MvcResult r = mvc.perform(authed(get("/api/v1/accounts/" + id + "/sessions"), read(body, "$.accessToken"))).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        return r.getResponse().getContentAsString();
    }

    @Test
    void listsOneRowPerDeviceMarksTheCurrentOneAndNeverShowsTokensOrIps() throws Exception {
        String email = uniqueEmail();
        verifiedWithoutSessions(email);
        String phone = loginWith(email, "iOS app");
        String web = loginWith(email, "Web");
        String json = list(web);

        assertThat(read(json, "$.length()")).isEqualTo("2");
        assertThat(rows(json).stream().filter(r -> (Boolean) r.get("current")).count()).isEqualTo(1);
        assertThat(labelOf(json, true)).isEqualTo("Web");
        assertThat(labelOf(json, false)).isEqualTo("iOS app");
        assertThat(json).doesNotContain(read(phone, "$.refreshToken")).doesNotContain(read(web, "$.refreshToken")).doesNotContain("ip");
        // Refreshing rotates the token but it is still one session.
        mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", read(phone, "$.refreshToken")))).andExpect(status().isOk());
        assertThat(read(list(web), "$.length()")).isEqualTo("2");
    }

    @Test
    void endingASessionStopsItsRefreshTokenAndTheSecondDeleteIs404() throws Exception {
        String email = uniqueEmail();
        verifiedWithoutSessions(email);
        String phone = loginWith(email, "iOS app");
        String web = loginWith(email, "Web");
        String id = read(web, "$.accountId");
        String phoneSession = sessionId(list(web), false);

        mvc.perform(authed(delete("/api/v1/accounts/" + id + "/sessions/" + phoneSession), read(web, "$.accessToken"))).andExpect(status().isNoContent());
        mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", read(phone, "$.refreshToken")))).andExpect(status().isUnauthorized());
        assertThat(read(list(web), "$.length()")).isEqualTo("1");
        mvc.perform(authed(delete("/api/v1/accounts/" + id + "/sessions/" + phoneSession), read(web, "$.accessToken"))).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from activity_log where action = 'ACCOUNT_SESSION_REVOKED' and subject_account_id = ?::uuid and target_id = ?::uuid and coalesce(details::text, '') not like '%iOS%'", Integer.class, id, phoneSession)).isEqualTo(1);
    }

    @Test
    void anotherAccountsSessionAndAnUnknownIdAreTheSame404AndSurvive() throws Exception {
        String a = registerVerifyAndLogin(uniqueEmail());
        String b = registerVerifyAndLogin(uniqueEmail());
        String bSession = read(list(b), "$[0].id");
        String before = read(list(b), "$.length()");
        String aId = read(a, "$.accountId");
        for (String sid : new String[] {bSession, UUID.randomUUID().toString()}) {
            mvc.perform(authed(delete("/api/v1/accounts/" + aId + "/sessions/" + sid), read(a, "$.accessToken"))).andExpect(status().isNotFound());
        }
        assertThat(read(list(b), "$.length()")).isEqualTo(before);
    }

    @Test
    void loggedOutAndRevokedSessionsDisappearFromTheList() throws Exception {
        String email = uniqueEmail();
        verifiedWithoutSessions(email);
        String one = loginWith(email, "A");
        String two = loginWith(email, "B");
        mvc.perform(authed(postJson("/api/v1/auth/logout", json("refreshToken", read(one, "$.refreshToken"))), read(one, "$.accessToken"))).andExpect(status().isNoContent());
        assertThat(read(list(two), "$.length()")).isEqualTo("1");
    }
}
