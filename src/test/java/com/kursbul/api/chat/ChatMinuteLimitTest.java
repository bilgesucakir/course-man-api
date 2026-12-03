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

/** The per-minute sending limit of API step 8 with a small value (3 messages a minute per account). */
@TestPropertySource(properties = "kursbul.rate-limit.chat-messages-per-account-per-minute=3")
class ChatMinuteLimitTest extends ApplicationTestBase {

    private MvcResult post(Login who, String url, String body) throws Exception {
        return mvc.perform(request(HttpMethod.POST, url).header("Authorization", "Bearer " + who.token())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    @Test
    void messagesPerMinuteAreLimitedPerAccountAndARefusedMessageIsNotSaved() throws Exception {
        Org o = org();
        Login u = plainUser();
        String conv = "/api/v1/accounts/" + u.accountId() + "/conversations";
        String id = read(post(u, conv, toJson(Map.of("providerId", o.providerId(), "body", "m1"))).getResponse().getContentAsString(), "$.id");
        for (int i = 2; i <= 3; i++) {
            assertThat(post(u, conv + "/" + id + "/messages", toJson(Map.of("body", "m" + i))).getResponse().getStatus()).isEqualTo(201);
        }
        MvcResult fourth = post(u, conv + "/" + id + "/messages", toJson(Map.of("body", "m4")));
        assertThat(fourth.getResponse().getStatus()).isEqualTo(429);
        assertThat(fourth.getResponse().getHeader("Retry-After")).isNotNull();
        assertThat(read(fourth.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(jdbc.queryForObject("select count(*) from message where conversation_id = ?::uuid", Integer.class, id)).isEqualTo(3);
        // The limit is per sender: the provider's reply and another user are not affected.
        assertThat(post(o.owner(), "/api/v1/providers/" + o.providerId() + "/conversations/" + id + "/messages", toJson(Map.of("body", "reply"))).getResponse().getStatus())
                .isEqualTo(201);
        Login v = plainUser();
        assertThat(post(v, "/api/v1/accounts/" + v.accountId() + "/conversations", toJson(Map.of("providerId", o.providerId(), "body", "hello"))).getResponse().getStatus())
                .isEqualTo(201);
    }
}
