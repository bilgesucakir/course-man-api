package com.kursbul.api.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.kursbul.api.support.ApplicationTestBase;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The sending, starting and reporting limits of API step 8, with small values: 4 messages a day, 2 new
 * threads a day and 2 reports a day per account. A refused request answers 429 with Retry-After and changes nothing.
 */
@TestPropertySource(properties = {
        "kursbul.rate-limit.chat-messages-per-account-per-minute=100",
        "kursbul.rate-limit.chat-messages-per-account-per-day=4",
        "kursbul.rate-limit.chat-starts-per-account-per-day=2",
        "kursbul.rate-limit.reports-per-account-per-day=2"})
class ChatLimitsTest extends ApplicationTestBase {

    private MvcResult post(Login who, String url, String body) throws Exception {
        return mvc.perform(request(HttpMethod.POST, url).header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    private static String conv(Login u) {
        return "/api/v1/accounts/" + u.accountId() + "/conversations";
    }

    private static String start(String providerId, String text) {
        return toJson(Map.of("providerId", providerId, "body", text));
    }

    private void assertLimited(MvcResult r) throws Exception {
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(429);
        assertThat(r.getResponse().getHeader("Retry-After")).isNotNull();
    }

    @Test
    void newThreadsPerDayAreLimitedButOldThreadsStillWork() throws Exception {
        Login u = plainUser();
        Org a = org();
        Org b = org();
        Org c = org();
        assertThat(post(u, conv(u), start(a.providerId(), "one")).getResponse().getStatus()).isEqualTo(201);
        assertThat(post(u, conv(u), start(b.providerId(), "two")).getResponse().getStatus()).isEqualTo(201);
        MvcResult third = post(u, conv(u), start(c.providerId(), "three"));
        assertLimited(third);
        assertThat(read(third.getResponse().getContentAsString(), "$.code")).isEqualTo("CHAT_START_LIMIT_REACHED");
        assertThat(jdbc.queryForObject("select count(*) from conversation where user_account_id = ?::uuid", Integer.class, u.accountId())).isEqualTo(2);
        // Writing in an existing thread through the start route is a message, not a new thread (the day limit is 4 messages: one more fits).
        assertThat(post(u, conv(u), start(a.providerId(), "again")).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void messagesPerDayAreLimitedPerSenderAndARefusedMessageIsNotSaved() throws Exception {
        Org o = org();
        Login u = plainUser();
        String id = read(post(u, conv(u), start(o.providerId(), "m1")).getResponse().getContentAsString(), "$.id");
        for (int i = 2; i <= 4; i++) {
            assertThat(post(u, conv(u) + "/" + id + "/messages", toJson(Map.of("body", "m" + i))).getResponse().getStatus()).isEqualTo(201);
        }
        MvcResult fifth = post(u, conv(u) + "/" + id + "/messages", toJson(Map.of("body", "m5")));
        assertLimited(fifth);
        assertThat(read(fifth.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(jdbc.queryForObject("select count(*) from message where conversation_id = ?::uuid", Integer.class, id)).isEqualTo(4);
        // The limit is per sender: the provider's reply and another user are not affected.
        assertThat(post(o.owner(), "/api/v1/providers/" + o.providerId() + "/conversations/" + id + "/messages", toJson(Map.of("body", "reply"))).getResponse().getStatus())
                .isEqualTo(201);
        Login v = plainUser();
        assertThat(post(v, conv(v), start(o.providerId(), "hello")).getResponse().getStatus()).isEqualTo(201);
    }


    @Test
    void reportsPerDayAreLimitedAndADuplicateDoesNotUseTheQuota() throws Exception {
        Org o = org();
        String course = course(o, "ART", null);
        Login u = plainUser();
        String url = "/api/v1/accounts/" + u.accountId() + "/reports";
        assertThat(post(u, url, toJson(Map.of("targetType", "COURSE", "targetId", course, "reason", "one"))).getResponse().getStatus()).isEqualTo(201);
        // A duplicate answers 409 before the limiter is asked.
        assertThat(post(u, url, toJson(Map.of("targetType", "COURSE", "targetId", course, "reason", "dup"))).getResponse().getStatus()).isEqualTo(409);
        assertThat(post(u, url, toJson(Map.of("targetType", "PROVIDER", "targetId", o.providerId(), "reason", "two"))).getResponse().getStatus()).isEqualTo(201);
        Org p = org();
        MvcResult third = post(u, url, toJson(Map.of("targetType", "PROVIDER", "targetId", p.providerId(), "reason", "three")));
        assertLimited(third);
        assertThat(jdbc.queryForObject("select count(*) from report where reporter_account_id = ?::uuid", Integer.class, u.accountId())).isEqualTo(2);
        // Another account is not affected.
        Login v = plainUser();
        assertThat(post(v, "/api/v1/accounts/" + v.accountId() + "/reports", toJson(Map.of("targetType", "PROVIDER", "targetId", p.providerId(), "reason", "ok")))
                .getResponse().getStatus()).isEqualTo(201);
    }
}
