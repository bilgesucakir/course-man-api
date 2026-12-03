package com.kursbul.api.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.SearchTestBase;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Owner decisions Q60 to Q62: the provider's own phone and email are public, the exact venue address only when the
 * provider switched it on, and an inactive provider disappears with its courses.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class VenueAndContactTest extends SearchTestBase {

    private static final String TAG = newTag();
    private static final String PROVIDER_EMAIL = "info-" + TAG + "@example.test";

    private Login owner;
    private String providerId;
    private String shownCourse;
    private String hiddenCourse;

    @BeforeEach
    void fixture() throws Exception {
        if (owner != null) {
            return;
        }
        owner = manager();
        providerId = createProviderNamed(owner, "CLUB", TAG + " Kulup");
        String put = "{\"version\":0,\"providerType\":\"CLUB\",\"name\":\"" + TAG + " Kulup\",\"phone\":\"0532 123 45 67\",\"email\":\""
                + PROVIDER_EMAIL + "\",\"website\":\"https://example.test/x\"}";
        MvcResult updated = mvc.perform(authed(putJson("/api/v1/providers/" + providerId, put), owner.token())).andReturn();
        assertThat(updated.getResponse().getStatus()).as(updated.getResponse().getContentAsString()).isEqualTo(200);

        int district = districtId(34, 0);
        String hidden = venue(owner, providerId, district, 40.9111, 29.0222, true, true, null, "ADDR-HIDDEN-" + TAG, "HALL-HIDDEN-" + TAG);
        String shown = venueShown(owner, providerId, district, 40.987, 29.012, true, "ADDR-SHOWN-" + TAG, "HALL-SHOWN-" + TAG);
        Map<String, Object> a = courseBody("SPORTS", TAG + " Gosterilen");
        a.put("locationMode", "VENUE");
        a.put("locationId", shown);
        shownCourse = publish(owner, providerId, a);
        Map<String, Object> b = courseBody("SPORTS", TAG + " Gizli");
        b.put("locationMode", "VENUE");
        b.put("locationId", hidden);
        hiddenCourse = publish(owner, providerId, b);
    }

    private String search() throws Exception {
        return publicOk("/api/v1/courses/search?size=50&q=" + TAG);
    }

    private String card(String body, String suffix) {
        List<Map<String, Object>> found = JsonPath.read(body, "$.items[?(@.name=='" + TAG + " " + suffix + "')]");
        assertThat(found).hasSize(1);
        return found.get(0).toString();
    }

    @Test
    void searchCardsShowTheExactVenueOnlyWhenSwitchedOn() throws Exception {
        String body = search();
        List<Object> shown = JsonPath.read(body, "$.items[?(@.name=='" + TAG + " Gosterilen')].exactVenue.addressLine");
        assertThat(shown).containsExactly("ADDR-SHOWN-" + TAG);
        assertThat(JsonPath.<List<String>>read(body, "$.items[?(@.name=='" + TAG + " Gosterilen')].exactVenue.label")).containsExactly("HALL-SHOWN-" + TAG);
        assertThat(JsonPath.<List<Number>>read(body, "$.items[?(@.name=='" + TAG + " Gosterilen')].exactVenue.latitude").get(0).doubleValue()).isEqualTo(40.987);
        assertThat(JsonPath.<List<Number>>read(body, "$.items[?(@.name=='" + TAG + " Gosterilen')].exactVenue.longitude").get(0).doubleValue()).isEqualTo(29.012);
        // The hidden venue: place names only, nothing exact anywhere in the body.
        assertThat(JsonPath.<List<Object>>read(body, "$.items[?(@.name=='" + TAG + " Gizli')].exactVenue").get(0)).isNull();
        assertThat(JsonPath.<List<String>>read(body, "$.items[?(@.name=='" + TAG + " Gizli')].districtName").get(0)).isNotBlank();
        assertThat(body).doesNotContain("ADDR-HIDDEN").doesNotContain("HALL-HIDDEN").doesNotContain("40.9111").doesNotContain("29.0222");
        assertThat(card(body, "Gizli")).doesNotContain("latitude");
        // Distance stays rounded to 0.1 km in both cases.
        String near = publicOk("/api/v1/courses/search?size=50&lat=40.99&lng=29.03&q=" + TAG);
        for (Number d : JsonPath.<List<Number>>read(near, "$.items[*].distanceKm")) {
            assertThat(d.doubleValue() * 10).isEqualTo(Math.rint(d.doubleValue() * 10));
        }
    }

    @Test
    void courseAndProviderPagesFollowTheSameSwitch() throws Exception {
        String shown = publicOk("/api/v1/courses/" + shownCourse + "/public");
        assertThat(JsonPath.<String>read(shown, "$.exactVenue.addressLine")).isEqualTo("ADDR-SHOWN-" + TAG);
        assertThat(JsonPath.<Number>read(shown, "$.exactVenue.latitude").doubleValue()).isEqualTo(40.987);
        String hidden = publicOk("/api/v1/courses/" + hiddenCourse + "/public");
        assertThat((Object) JsonPath.read(hidden, "$.exactVenue")).isNull();
        assertThat(hidden).doesNotContain("ADDR-HIDDEN").doesNotContain("HALL-HIDDEN").doesNotContain("40.9111");

        String page = publicOk("/api/v1/providers/" + providerId + "/public");
        assertThat(JsonPath.<List<String>>read(page, "$.venues[*].exact.addressLine")).containsExactly("ADDR-SHOWN-" + TAG);
        assertThat(JsonPath.<Integer>read(page, "$.venues.length()")).isEqualTo(2);
        assertThat(page).doesNotContain("ADDR-HIDDEN").doesNotContain("HALL-HIDDEN").doesNotContain("40.9111");
        // The shown courses of the provider carry their own exact venue.
        assertThat(JsonPath.<List<String>>read(page, "$.courses[*].exactVenue.addressLine")).containsExactly("ADDR-SHOWN-" + TAG);
    }

    @Test
    void theProvidersOwnContactIsPublicButNeverTheManagersAccount() throws Exception {
        String page = publicOk("/api/v1/providers/" + providerId + "/public");
        assertThat(JsonPath.<String>read(page, "$.contact.phone")).isEqualTo("+905321234567");
        assertThat(JsonPath.<String>read(page, "$.contact.email")).isEqualTo(PROVIDER_EMAIL);
        String course = publicOk("/api/v1/courses/" + shownCourse + "/public");
        assertThat(JsonPath.<String>read(course, "$.providerContact.phone")).isEqualTo("+905321234567");
        assertThat(JsonPath.<String>read(course, "$.providerContact.email")).isEqualTo(PROVIDER_EMAIL);
        for (String body : List.of(page, course, search(), publicOk("/api/v1/providers/search?q=" + TAG))) {
            assertThat(body).doesNotContain(owner.email()).doesNotContain(owner.accountId());
        }
        // The cards carry no contact data.
        assertThat(search()).doesNotContain(PROVIDER_EMAIL).doesNotContain("5321234567");
    }

    @Test
    void providerResponseHasActiveAndItCannotBeSetByProviders() throws Exception {
        MvcResult own = mvc.perform(authed(getReq("/api/v1/providers/" + providerId), owner.token())).andReturn();
        assertThat(JsonPath.<Boolean>read(own.getResponse().getContentAsString(), "$.active")).isTrue();
        int version = JsonPath.<Integer>read(own.getResponse().getContentAsString(), "$.version");
        String put = "{\"active\":false,\"version\":" + version + ",\"providerType\":\"CLUB\",\"name\":\"" + TAG + " Kulup\",\"phone\":\"0532 123 45 67\"}";
        MvcResult r = mvc.perform(authed(putJson("/api/v1/providers/" + providerId, put), owner.token())).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(jdbc.queryForObject("select active from provider where id = ?::uuid", Boolean.class, providerId)).isTrue();
    }

    @Test
    void anInactiveProviderAndItsCoursesDisappear() throws Exception {
        Login other = manager();
        String id = createProviderNamed(other, "CLUB", TAG + " Pasif Kulup");
        venue(other, id, districtId(34, 0), 40.95, 29.0, true, true, null, "ADDR-P", "HALL-P");
        String course = publish(other, id, courseBody("ART", TAG + " Pasif Kurs"));
        String q = "/api/v1/courses/search?q=" + TAG + "%20pasif";
        MvcResult before = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/courses/search").param("q", TAG + " pasif")).andReturn();
        assertThat(before.getResponse().getContentAsString()).contains("Pasif Kurs");
        assertThat(status("/api/v1/providers/" + id + "/public")).isEqualTo(200);

        jdbc.update("update provider set active = false where id = ?::uuid", id);
        MvcResult after = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/courses/search").param("q", TAG + " pasif")).andReturn();
        assertThat(after.getResponse().getContentAsString()).doesNotContain("Pasif Kurs");
        MvcResult providers = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/providers/search").param("q", TAG + " pasif")).andReturn();
        assertThat(providers.getResponse().getContentAsString()).doesNotContain("Pasif Kulup");
        MvcResult missing = publicGet("/api/v1/courses/" + UUID.randomUUID() + "/public");
        MvcResult hiddenCourse = publicGet("/api/v1/courses/" + course + "/public");
        assertThat(hiddenCourse.getResponse().getStatus()).isEqualTo(404);
        assertThat(hiddenCourse.getResponse().getContentAsString()).isEqualTo(missing.getResponse().getContentAsString());
        MvcResult missingProvider = publicGet("/api/v1/providers/" + UUID.randomUUID() + "/public");
        MvcResult hiddenProvider = publicGet("/api/v1/providers/" + id + "/public");
        assertThat(hiddenProvider.getResponse().getStatus()).isEqualTo(404);
        assertThat(hiddenProvider.getResponse().getContentAsString()).isEqualTo(missingProvider.getResponse().getContentAsString());
        // The manager still sees it, and it comes back when switched on again.
        MvcResult own = mvc.perform(authed(getReq("/api/v1/providers/" + id), other.token())).andReturn();
        assertThat(JsonPath.<Boolean>read(own.getResponse().getContentAsString(), "$.active")).isFalse();
        jdbc.update("update provider set active = true where id = ?::uuid", id);
        assertThat(status("/api/v1/providers/" + id + "/public")).isEqualTo(200);
        assertThat(q).isNotBlank();
    }
}
