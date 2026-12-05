package com.kursbul.api.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Helpers for the search tests (API step 5): providers, venues and published courses built through the real API, and
 * public GET calls without a token. The database is shared by all test classes, so every test class uses its own
 * random tag in names and searches with {@code q=<tag>}.
 */
public abstract class SearchTestBase extends ProviderTestBase {

    protected static String newTag() {
        return "tg" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    protected static Map<String, Object> slot(int day, String start, String end) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dayOfWeek", day);
        m.put("startTime", start);
        m.put("endTime", end);
        return m;
    }

    protected static String toJson(Object o) {
        if (o == null) {
            return "null";
        }
        if (o instanceof Map<?, ?> map) {
            List<String> parts = new ArrayList<>();
            map.forEach((k, v) -> parts.add("\"" + k + "\":" + toJson(v)));
            return "{" + String.join(",", parts) + "}";
        }
        if (o instanceof Iterable<?> it) {
            List<String> parts = new ArrayList<>();
            it.forEach(v -> parts.add(toJson(v)));
            return "[" + String.join(",", parts) + "]";
        }
        if (o instanceof Number || o instanceof Boolean) {
            return o.toString();
        }
        return "\"" + o.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    protected int branchOf(String type) {
        return jdbc.queryForObject("select b.id from branch b join branch_category c on c.id = b.category_id "
                + "where c.type = ? and b.active order by b.id limit 1", Integer.class, type);
    }

    /** A valid online course body of the given type. Tests change single fields. */
    protected Map<String, Object> courseBody(String type, String name) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("lessonFormat", "GROUP");
        m.put("name", name);
        m.put("branchId", branchOf(type));
        m.put("locationMode", "ONLINE");
        m.put("gender", "ALL");
        if ("EDUCATION".equals(type)) {
            m.put("gradeMin", 9);
            m.put("gradeMax", 12);
        } else {
            m.put("ageMin", 8);
            m.put("ageMax", 12);
        }
        m.put("disabilityApproach", "STANDARD");
        m.put("periodType", "ALL_YEAR");
        m.put("scheduleSlots", List.of(slot(1, "17:00", "18:30"), slot(3, "17:00", "18:30")));
        m.put("free", true);
        m.put("equipmentNeeded", false);
        m.put("hasOtherFees", false);
        return m;
    }

    /** A venue of the provider at a point, in a district, with answers for all five accessibility features. */
    protected String venue(Login owner, String providerId, int districtId, double lat, double lon, boolean primary,
                           boolean accessible, Integer neighborhoodId, String address, String label) throws Exception {
        String answers = "{\"STEP_FREE_ACCESS\":" + accessible + ",\"LIFT_OR_SINGLE_FLOOR\":false,\"ACCESSIBLE_TOILET\":" + accessible
                + ",\"ACCESSIBLE_CHANGING_ROOM\":false,\"ACCESSIBLE_PARKING\":false}";
        String body = locationBody(districtId, lat, lon, primary, answers, null)
                .replace("Test Sokak 1", address).replace("Main hall", label);
        if (neighborhoodId != null) {
            body = body.replace("\"neighborhoodId\":" + anyNeighborhoodIn(districtId), "\"neighborhoodId\":" + neighborhoodId);
        }
        MvcResult r = postAs(owner, "/api/v1/providers/" + providerId + "/locations", body);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return read(r.getResponse().getContentAsString(), "$.id");
    }

    /** Like {@link #venue} but with showExactAddress switched on or off. */
    protected String venueShown(Login owner, String providerId, int districtId, double lat, double lon, boolean showExact,
                                String address, String label) throws Exception {
        return venueShown(owner, providerId, districtId, lat, lon, showExact, false, address, label);
    }

    /** Like {@link #venueShown} and the venue may be the primary one (a course can only be published when the provider has a primary venue). */
    protected String venueShown(Login owner, String providerId, int districtId, double lat, double lon, boolean showExact, boolean primary,
                                String address, String label) throws Exception {
        String body = locationBody(districtId, lat, lon, primary, ALL_ANSWERS, null).replace("Test Sokak 1", address).replace("Main hall", label);
        body = "{\"showExactAddress\":" + showExact + "," + body.substring(1);
        MvcResult r = postAs(owner, "/api/v1/providers/" + providerId + "/locations", body);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return read(r.getResponse().getContentAsString(), "$.id");
    }

    protected String createProviderNamed(Login owner, String type, String name) throws Exception {
        MvcResult r = postAs(owner, "/api/v1/providers", providerBody(type, name));
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return read(r.getResponse().getContentAsString(), "$.id");
    }

    /** Creates a course (201) and returns its id; it is a draft. */
    protected String draft(Login owner, String providerId, Map<String, Object> body) throws Exception {
        MvcResult r = postAs(owner, "/api/v1/providers/" + providerId + "/courses", toJson(body));
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return read(r.getResponse().getContentAsString(), "$.id");
    }

    /** Creates and publishes a course; returns its id. */
    protected String publish(Login owner, String providerId, Map<String, Object> body) throws Exception {
        String id = draft(owner, providerId, body);
        courseAction(owner, providerId, id, "publish", 200);
        return id;
    }

    protected void courseAction(Login owner, String providerId, String courseId, String action, int expected) throws Exception {
        MvcResult r = postAs(owner, "/api/v1/providers/" + providerId + "/courses/" + courseId + "/" + action, "");
        assertThat(r.getResponse().getStatus()).as(action + " " + r.getResponse().getContentAsString()).isEqualTo(expected);
    }

    /** Public GET without a token. */
    protected MvcResult publicGet(String url) throws Exception {
        return mvc.perform(get(url)).andReturn();
    }

    protected String publicOk(String url) throws Exception {
        MvcResult r = publicGet(url);
        assertThat(r.getResponse().getStatus()).as(url + " " + r.getResponse().getContentAsString()).isEqualTo(200);
        return r.getResponse().getContentAsString();
    }

    protected List<String> itemNames(String pageJson) {
        return JsonPath.read(pageJson, "$.items[*].name");
    }

    protected int status(String url) throws Exception {
        return publicGet(url).getResponse().getStatus();
    }

    protected String code(String url) throws Exception {
        return read(publicGet(url).getResponse().getContentAsString(), "$.code");
    }
}
