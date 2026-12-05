package com.kursbul.api.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.ApplicationTestBase;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Reports (API step 8, doc 21): the three target types, who may report what, one open report per reporter and target,
 * validation, and that reviews are refused and not exposed anywhere.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReportTest extends ApplicationTestBase {

    private Org org;
    private String courseId;

    @BeforeEach
    void fixture() throws Exception {
        if (org == null) {
            org = org();
            courseId = course(org, "ART", null);
        }
    }

    // ---------------------------------------------------------------- helpers

    private String ok(String method, Login who, String url, String body, int status) throws Exception {
        MockHttpServletRequestBuilder b = request(HttpMethod.valueOf(method), url);
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        if (who != null) {
            b.header("Authorization", "Bearer " + who.token());
        }
        MvcResult r = mvc.perform(b).andReturn();
        assertThat(r.getResponse().getStatus()).as(method + " " + url + " " + r.getResponse().getContentAsString()).isEqualTo(status);
        return r.getResponse().getContentAsString();
    }

    private String code(String method, Login who, String url, String body, int status) throws Exception {
        return read(ok(method, who, url, body, status), "$.code");
    }

    private static String rBase(Login u) {
        return "/api/v1/accounts/" + u.accountId() + "/reports";
    }

    private static String report(String type, String targetId, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("targetType", type);
        m.put("targetId", targetId);
        m.put("reason", reason);
        return toJson(m);
    }

    private String startThread(Login u, Org o, String text) throws Exception {
        return read(ok("POST", u, "/api/v1/accounts/" + u.accountId() + "/conversations",
                toJson(Map.of("providerId", o.providerId(), "body", text)), 201), "$.id");
    }

    private String firstMessageId(Login who, String url) throws Exception {
        return read(ok("GET", who, url, null, 200), "$.items[0].id");
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    // ---------------------------------------------------------------- courses and providers

    @Test
    void anyVerifiedAccountReportsAPublicCourseAndSeesOnlyTheMinimalFieldsInItsList() throws Exception {
        Login u = plainUser();
        String created = ok("POST", u, rBase(u), report("COURSE", courseId, "  The price is wrong  "), 201);
        assertThat(read(created, "$.targetType")).isEqualTo("COURSE");
        assertThat(read(created, "$.status")).isEqualTo("OPEN");
        assertThat((Map<String, Object>) JsonPath.read(created, "$")).containsOnlyKeys("id", "targetType", "status", "createdAt");
        assertThat(jdbc.queryForObject("select reason from report where id = ?::uuid", String.class, read(created, "$.id"))).isEqualTo("The price is wrong");
        assertThat(jdbc.queryForObject("select target_id::text from report where id = ?::uuid", String.class, read(created, "$.id"))).isEqualTo(courseId);

        String list = ok("GET", u, rBase(u), null, 200);
        assertThat(read(list, "$.totalElements")).isEqualTo("1");
        assertThat((Map<String, Object>) JsonPath.read(list, "$.items[0]")).containsOnlyKeys("id", "targetType", "status", "createdAt");
        assertThat(list).doesNotContain("price is wrong");
    }

    @Test
    void aProviderCanBeReportedAndManagersReportAsThemselvesThroughTheSameRoute() throws Exception {
        Login u = plainUser();
        assertThat(read(ok("POST", u, rBase(u), report("PROVIDER", org.providerId(), "Wrong phone number"), 201), "$.targetType")).isEqualTo("PROVIDER");
        Org other = org();
        Login manager = other.owner();
        ok("POST", manager, rBase(manager), report("PROVIDER", org.providerId(), "Pretends to be us"), 201);
        ok("POST", manager, rBase(manager), report("COURSE", courseId, "Copied our text"), 201);
        assertThat(read(ok("GET", manager, rBase(manager), null, 200), "$.totalElements")).isEqualTo("2");
        assertThat(count("select count(*) from report where reporter_account_id = ?::uuid", manager.accountId())).isEqualTo(2);
    }

    @Test
    void hiddenCoursesAndProvidersAnswerLikeMissingOnes() throws Exception {
        Login u = plainUser();
        String missingCourse = ok("POST", u, rBase(u), report("COURSE", random(), "x"), 404);
        String missingProvider = ok("POST", u, rBase(u), report("PROVIDER", random(), "x"), 404);
        assertThat(read(missingCourse, "$.code")).isEqualTo("COURSE_NOT_FOUND");
        assertThat(read(missingProvider, "$.code")).isEqualTo("PROVIDER_NOT_FOUND");

        String draft = draft(org.owner(), org.providerId(), courseBody("ART", "Draft " + newTag()));
        String archived = course(org, "ART", null);
        courseAction(org.owner(), org.providerId(), archived, "archive", 200);
        for (String hidden : List.of(draft, archived)) {
            assertThat(ok("POST", u, rBase(u), report("COURSE", hidden, "x"), 404)).isEqualTo(missingCourse);
        }
        Org off = org();
        String offCourse = course(off, "ART", null);
        jdbc.update("update provider set active = false where id = ?::uuid", off.providerId());
        assertThat(ok("POST", u, rBase(u), report("PROVIDER", off.providerId(), "x"), 404)).isEqualTo(missingProvider);
        assertThat(ok("POST", u, rBase(u), report("COURSE", offCourse, "x"), 404)).isEqualTo(missingCourse);
        Org dead = org();
        String deadCourse = course(dead, "ART", null);
        jdbc.update("update account set status = 'DISABLED' where id in (?::uuid, ?::uuid)", dead.owner().accountId(), dead.staff().accountId());
        assertThat(ok("POST", u, rBase(u), report("PROVIDER", dead.providerId(), "x"), 404)).isEqualTo(missingProvider);
        assertThat(ok("POST", u, rBase(u), report("COURSE", deadCourse, "x"), 404)).isEqualTo(missingCourse);
        // A course id given as a provider (and the other way round) is not found either.
        assertThat(ok("POST", u, rBase(u), report("PROVIDER", courseId, "x"), 404)).isEqualTo(missingProvider);
        assertThat(ok("POST", u, rBase(u), report("COURSE", org.providerId(), "x"), 404)).isEqualTo(missingCourse);
        assertThat(count("select count(*) from report where reporter_account_id = ?::uuid", u.accountId())).isZero();
    }

    // ---------------------------------------------------------------- messages

    @Test
    void aMessageCanBeReportedOnlyByTheTwoSidesOfItsThread() throws Exception {
        Login u = plainUser();
        String thread = startThread(u, org, "Something rude");
        String msgUrl = "/api/v1/accounts/" + u.accountId() + "/conversations/" + thread + "/messages";
        String userMessage = firstMessageId(u, msgUrl);
        String replyId = read(ok("POST", org.owner(), "/api/v1/providers/" + org.providerId() + "/conversations/" + thread + "/messages",
                toJson(Map.of("body", "A rude reply")), 201), "$.id");

        // The user reports the provider's reply; a manager (the staff member, not the one who wrote it) reports the user's message.
        assertThat(read(ok("POST", u, rBase(u), report("MESSAGE", replyId, "Insulting"), 201), "$.targetType")).isEqualTo("MESSAGE");
        assertThat(read(ok("POST", org.staff(), rBase(org.staff()), report("MESSAGE", userMessage, "Spam"), 201), "$.status")).isEqualTo("OPEN");
        // The text of the message is not copied into the report or the log.
        assertThat(count("select count(*) from report where reason like '%rude%'")).isZero();

        // Strangers: another user, a manager of another provider and an admin can't even see that the message exists.
        Login stranger = plainUser();
        Org other = org();
        String missing = ok("POST", stranger, rBase(stranger), report("MESSAGE", random(), "x"), 404);
        assertThat(read(missing, "$.code")).isEqualTo("MESSAGE_NOT_FOUND");
        for (Login who : List.of(stranger, other.owner(), admin())) {
            assertThat(ok("POST", who, rBase(who), report("MESSAGE", replyId, "x"), 404)).isEqualTo(missing);
            assertThat(ok("POST", who, rBase(who), report("MESSAGE", userMessage, "x"), 404)).isEqualTo(missing);
            assertThat(count("select count(*) from report where reporter_account_id = ?::uuid", who.accountId())).isZero();
        }
        // A thread is blocked: reporting still works.
        ok("POST", u, "/api/v1/accounts/" + u.accountId() + "/conversations/" + thread + "/block", null, 200);
        Login another = plainUser();
        String thread2 = startThread(another, org, "Hi");
        String m2 = firstMessageId(another, "/api/v1/accounts/" + another.accountId() + "/conversations/" + thread2 + "/messages");
        ok("POST", another, "/api/v1/accounts/" + another.accountId() + "/conversations/" + thread2 + "/block", null, 200);
        ok("POST", another, rBase(another), report("MESSAGE", m2, "Blocked and reporting"), 201);
        // Someone whose own thread it is, but who is another user: not readable.
        assertThat(ok("POST", another, rBase(another), report("MESSAGE", userMessage, "x"), 404)).isEqualTo(missing);
    }

    // ---------------------------------------------------------------- duplicates

    @Test
    void oneOpenReportPerReporterAndTargetButAnotherReporterOrAClosedReportIsFine() throws Exception {
        Login u = plainUser();
        Login v = plainUser();
        String first = ok("POST", u, rBase(u), report("COURSE", courseId, "First"), 201);
        assertThat(code("POST", u, rBase(u), report("COURSE", courseId, "Second try"), 409)).isEqualTo("ALREADY_REPORTED");
        assertThat(count("select count(*) from report where reporter_account_id = ?::uuid", u.accountId())).isEqualTo(1);
        // Another reporter, another target type with the same id kind, and another target are all fine.
        ok("POST", v, rBase(v), report("COURSE", courseId, "Mine too"), 201);
        ok("POST", u, rBase(u), report("PROVIDER", org.providerId(), "Different target"), 201);
        // Once the report is closed (admin work, step 9) the reporter may report again.
        jdbc.update("update report set status = 'RESOLVED', resolved_at = now() where id = ?::uuid", read(first, "$.id"));
        ok("POST", u, rBase(u), report("COURSE", courseId, "New problem"), 201);
        assertThat(code("POST", u, rBase(u), report("COURSE", courseId, "And again"), 409)).isEqualTo("ALREADY_REPORTED");
        // The database refuses two open reports of the same reporter and target, whatever the service says.
        DataIntegrityViolationException e = assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbc.update("insert into report (id, reporter_account_id, target_type, target_id, reason, status) "
                        + "values (gen_random_uuid(), ?::uuid, 'COURSE', ?::uuid, 'dup', 'OPEN')", u.accountId(), courseId));
        assertThat(e).isNotNull();
    }

    // ---------------------------------------------------------------- validation

    @Test
    void validationAndReviewsRefused() throws Exception {
        Login u = plainUser();
        assertThat(code("POST", u, rBase(u), report("REVIEW", random(), "x"), 400)).isEqualTo("REPORT_TARGET_NOT_SUPPORTED");
        assertThat(code("POST", u, rBase(u), report("COMMENT", random(), "x"), 400)).isEqualTo("INVALID_REQUEST");
        for (String bad : List.of("", "    ", "x".repeat(501))) {
            assertThat(code("POST", u, rBase(u), report("COURSE", courseId, bad), 400)).as("[" + bad.length() + "]").isEqualTo("VALIDATION_FAILED");
        }
        ok("POST", u, rBase(u), report("COURSE", courseId, "x".repeat(500)), 201); // exactly 500 is fine
        assertThat(code("POST", u, rBase(u), "{\"targetType\":\"COURSE\",\"reason\":\"x\"}", 400)).isEqualTo("VALIDATION_FAILED");
        assertThat(code("POST", u, rBase(u), "{\"targetType\":\"COURSE\",\"targetId\":\"not-a-uuid\",\"reason\":\"x\"}", 400)).isEqualTo("INVALID_REQUEST");
        assertThat(code("POST", u, rBase(u), "{\"targetType\":\"PROVIDER\",\"targetId\":\"" + org.providerId() + "\",\"reason\":\"x\",\"reporterAccountId\":\"" + u.accountId() + "\"}", 400))
                .isEqualTo("INVALID_REQUEST");
        assertThat(code("POST", u, rBase(u), "{\"targetType\":\"PROVIDER\",\"targetId\":\"" + org.providerId() + "\",\"reason\":\"x\",\"status\":\"RESOLVED\"}", 400))
                .isEqualTo("INVALID_REQUEST");
        assertThat(count("select count(*) from report where reporter_account_id = ? ::uuid and target_type = 'REVIEW'", u.accountId())).isZero();
    }

    @Test
    void reviewsAreNotExposedAnywhere() throws Exception {
        Login u = plainUser();
        for (String url : List.of("/api/v1/accounts/" + u.accountId() + "/reviews", "/api/v1/providers/" + org.providerId() + "/reviews",
                "/api/v1/courses/" + courseId + "/reviews", "/api/v1/reviews")) {
            int status = mvc.perform(request(HttpMethod.GET, url).header("Authorization", "Bearer " + u.token())).andReturn().getResponse().getStatus();
            assertThat(status).as(url).isIn(403, 404);
        }
        String page = publicOk("/api/v1/courses/" + courseId + "/public");
        assertThat(page.toLowerCase()).doesNotContain("review").doesNotContain("rating");
        assertThat(publicOk("/api/v1/providers/" + org.providerId() + "/public").toLowerCase()).doesNotContain("review").doesNotContain("rating");
    }

    // ---------------------------------------------------------------- access

    @Test
    void reportsAreSelfOnlyAndTheListIsScopedToTheReporter() throws Exception {
        Login u = plainUser();
        Login v = plainUser();
        Login admin = admin();
        ok("POST", u, rBase(u), report("COURSE", courseId, "Mine"), 201);
        ok("POST", v, rBase(v), report("PROVIDER", org.providerId(), "Theirs"), 201);
        for (Login who : List.of(v, admin)) {
            assertThat(code("GET", who, rBase(u), null, 403)).isEqualTo("FORBIDDEN");
            assertThat(code("POST", who, rBase(u), report("COURSE", courseId, "x"), 403)).isEqualTo("FORBIDDEN");
        }
        assertThat(code("GET", null, rBase(u), null, 401)).isEqualTo("UNAUTHENTICATED");
        assertThat(code("POST", null, rBase(u), report("COURSE", courseId, "x"), 401)).isEqualTo("UNAUTHENTICATED");
        String mine = ok("GET", u, rBase(u), null, 200);
        assertThat(read(mine, "$.totalElements")).isEqualTo("1");
        assertThat(read(mine, "$.items[0].targetType")).isEqualTo("COURSE");
        // Paging and the order (newest first).
        ok("POST", u, rBase(u), report("PROVIDER", org.providerId(), "Second"), 201);
        assertThat(JsonPath.<List<String>>read(ok("GET", u, rBase(u), null, 200), "$.items[*].targetType")).containsExactly("PROVIDER", "COURSE");
        assertThat(read(ok("GET", u, rBase(u) + "?size=1&page=1", null, 200), "$.items[0].targetType")).isEqualTo("COURSE");
    }

    @Test
    void theActivityLogRecordsTheReportWithoutTheReason() throws Exception {
        Login u = plainUser();
        String secret = "REASON-SECRET-" + newTag();
        String id = read(ok("POST", u, rBase(u), report("COURSE", courseId, secret), 201), "$.id");
        assertThat(count("select count(*) from activity_log where action = 'REPORT_CREATED' and target_id = ?::uuid and details ->> 'targetType' = 'COURSE'", id)).isEqualTo(1);
        assertThat(count("select count(*) from activity_log where details::text like ?", "%" + secret + "%")).isZero();
    }

    @Test
    void deletingTheReportersAccountDeletesItsOpenReportsAndKeepsClosedOnesWithoutAReporter() throws Exception {
        Login u = plainUser();
        String open = read(ok("POST", u, rBase(u), report("COURSE", courseId, "Evidence"), 201), "$.id");
        String closed = read(ok("POST", u, rBase(u), report("PROVIDER", org.providerId(), "Personal words"), 201), "$.id");
        jdbc.update("update report set status = 'DISMISSED', resolved_at = now() where id = ?::uuid", closed);
        ok("DELETE", u, "/api/v1/accounts/" + u.accountId(), "{\"password\":\"" + PASSWORD + "\"}", 204);
        assertThat(count("select count(*) from report where id = ?::uuid", open)).isZero();
        assertThat(count("select count(*) from report where id = ?::uuid and reporter_account_id is null and reason not like '%Personal%'", closed)).isEqualTo(1);
    }
}
