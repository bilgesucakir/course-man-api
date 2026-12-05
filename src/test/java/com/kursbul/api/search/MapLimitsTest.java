package com.kursbul.api.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.SearchTestBase;
import java.util.Map;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The limits of the course map (doc 18). Own context with tiny limits (at most 2 pins and 4 courses; the real ones are
 * 300 and 1000) and a low per-IP rate limit. The rate limit test runs last because it uses up the budget of the IP.
 */
@TestPropertySource(properties = {
        "kursbul.map.max-pins=2",
        "kursbul.map.max-courses=4",
        "kursbul.rate-limit.map-per-ip=8"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MapLimitsTest extends SearchTestBase {

    private Map<String, Object> venueCourse(String name, String venueId) {
        Map<String, Object> m = courseBody("SPORTS", name);
        m.put("locationMode", "VENUE");
        m.put("locationId", venueId);
        return m;
    }

    @Test
    @Order(1)
    void moreThanTheMaximumOfPinsIsCutAndSaidSo() throws Exception {
        String tag = newTag();
        Login owner = manager();
        String provider = createProviderNamed(owner, "CLUB", tag + " Cok Ilce Kulubu");
        int city = jdbc.queryForObject("select city_id from district where id = ?", Integer.class, districtId(34, 0));
        // Three districts: three exact pins, one course each.
        for (int i = 0; i < 3; i++) {
            String venue = venueShown(owner, provider, districtId(34, i), 40.9 + i / 100.0, 29.0 + i / 100.0, true, i == 0, "ADDR-" + i + tag, "HALL-" + i + tag);
            publish(owner, provider, venueCourse(tag + " Kurs " + i, venue));
        }
        String body = publicOk("/api/v1/courses/map?q=" + tag + "&cityId=" + city);
        assertThat(JsonPath.<Integer>read(body, "$.pinCount")).isEqualTo(2);
        assertThat(JsonPath.<Integer>read(body, "$.pins.length()")).isEqualTo(2);
        assertThat(JsonPath.<Integer>read(body, "$.courseCount")).isEqualTo(2);
        assertThat(JsonPath.<Boolean>read(body, "$.truncated")).isTrue();
        // Within the limit nothing is cut.
        String two = publicOk("/api/v1/courses/map?q=" + tag + "&districtId=" + districtId(34, 0));
        assertThat(JsonPath.<Boolean>read(two, "$.truncated")).isFalse();
    }

    @Test
    @Order(2)
    void moreThanTheMaximumOfCoursesIsCutAndSaidSo() throws Exception {
        String tag = newTag();
        Login owner = manager();
        String provider = createProviderNamed(owner, "CLUB", tag + " Cok Kurslu Kulup");
        String venue = venueShown(owner, provider, districtId(34, 0), 40.9, 29.0, true, true, "ADDR-" + tag, "HALL-" + tag);
        for (int i = 0; i < 5; i++) {
            publish(owner, provider, venueCourse(tag + " Kurs " + i, venue));
        }
        String body = publicOk("/api/v1/courses/map?q=" + tag + "&districtId=" + districtId(34, 0));
        assertThat(JsonPath.<Integer>read(body, "$.courseCount")).isEqualTo(4);
        assertThat(JsonPath.<Integer>read(body, "$.pins[0].courseCount")).isEqualTo(4);
        assertThat(JsonPath.<Boolean>read(body, "$.truncated")).isTrue();
    }

    @Test
    @Order(3)
    void theMapIsLimitedPerIpAndAnswers429WithRetryAfter() throws Exception {
        int ok = 0;
        MvcResult last = null;
        for (int i = 0; i < 12; i++) {
            last = publicGet("/api/v1/courses/map?q=" + newTag() + "&districtId=" + districtId(34, 0));
            if (last.getResponse().getStatus() == 429) {
                break;
            }
            assertThat(last.getResponse().getStatus()).isEqualTo(200);
            ok++;
        }
        assertThat(last.getResponse().getStatus()).isEqualTo(429);
        assertThat(ok).isLessThanOrEqualTo(8);
        assertThat(read(last.getResponse().getContentAsString(), "$.code")).isEqualTo("TOO_MANY_REQUESTS");
        assertThat(last.getResponse().getHeader("Retry-After")).isNotBlank();
        // The search has its own budget (the map does not use it up).
        assertThat(status("/api/v1/courses/search?q=" + newTag())).isEqualTo(200);
    }
}
