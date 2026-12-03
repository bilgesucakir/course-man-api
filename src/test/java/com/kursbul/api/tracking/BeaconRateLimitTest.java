package com.kursbul.api.tracking;

import static org.assertj.core.api.Assertions.assertThat;

import com.kursbul.api.support.SearchTestBase;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/** The beacons are limited per IP (doc 22), so a counter cannot be pumped cheaply. Own context with a low limit. The IP is only a key in memory. */
@TestPropertySource(properties = "kursbul.rate-limit.beacon-per-ip=3")
class BeaconRateLimitTest extends SearchTestBase {

    @Test
    void beaconsAreLimitedPerIpAndTheCounterStopsAtTheLimit() throws Exception {
        Login owner = manager();
        String providerId = createProviderNamed(owner, "CLUB", newTag() + " Kulup");
        String venue = venue(owner, providerId, districtId(34, 3), 40.99, 29.03, true, true, null, "Test Sokak 1", "Hall");
        Map<String, Object> body = courseBody("SPORTS", newTag() + " Kurs");
        body.put("locationMode", "VENUE");
        body.put("locationId", venue);
        String course = publish(owner, providerId, body);
        String url = "/api/v1/courses/" + course + "/events/contact-tap";
        for (int i = 0; i < 3; i++) {
            assertThat(mvc.perform(postJson(url, "{\"kind\":\"PHONE\"}")).andReturn().getResponse().getStatus()).isEqualTo(204);
        }
        MvcResult limited = mvc.perform(postJson(url, "{\"kind\":\"PHONE\"}")).andReturn();
        assertThat(limited.getResponse().getStatus()).isEqualTo(429);
        assertThat(read(limited.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(limited.getResponse().getHeader("Retry-After")).isNotBlank();
        // The apply-start beacon shares the budget, and a missing course is limited too (the limit comes first).
        assertThat(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/courses/" + UUID.randomUUID() + "/events/apply-start"))
                .andReturn().getResponse().getStatus()).isEqualTo(429);
        assertThat(jdbc.queryForObject("select sum(contact_taps) from course_daily_counter where course_id = ?::uuid", Integer.class, course)).isEqualTo(3);
    }
}
