package com.kursbul.api.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.AdminTestBase;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * The moderation actions (API step 9b, doc 23): the provider switch, account suspension, taking a course down and removing a
 * message. Each action is checked from the outside (what the public, the chat and the login see), then in the log.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminModerationTest extends AdminTestBase {

    private static final String A = "/api/v1/admin";

    private Login admin;

    @BeforeEach
    void fixture() throws Exception {
        if (admin == null) {
            admin = admin();
        }
    }

    /** A club with a venue, a staff member and one published course named "Kurs {tag}". */
    private record Club(Org org, String tag, String courseId) {
    }

    private Club club() throws Exception {
        Login owner = manager();
        Login staff = manager();
        String tag = newTag();
        String providerId = createProviderNamed(owner, "CLUB", "Club " + tag);
        addMember(providerId, staff.accountId(), "STAFF");
        String venue = venue(owner, providerId, districtId(34, 0), 40.99, 29.03, true, true, null, "Test Sokak 1", "Main hall");
        Map<String, Object> body = courseBody("ART", "Kurs " + tag);
        body.put("locationMode", "VENUE");
        body.put("locationId", venue);
        String courseId = publish(owner, providerId, body);
        return new Club(orgOf(owner, staff, providerId), tag, courseId);
    }

    private List<String> foundCourses(Club c) throws Exception {
        return itemNames(publicOk("/api/v1/courses/search?q=" + c.tag()));
    }

    private List<String> foundProviders(Club c) throws Exception {
        return itemNames(publicOk("/api/v1/providers/search?q=" + c.tag()));
    }

    // ---------------------------------------------------------------- provider switch

    @Test
    void deactivatingAProviderHidesItAndStopsChatSendingAndActivatingBringsItBack() throws Exception {
        Club c = club();
        Org o = c.org();
        Login family = plainUser();
        String[] thread = startThread(family, o, "Hello club");
        String courseUrl = "/api/v1/courses/" + c.courseId() + "/public";
        String providerUrl = "/api/v1/providers/" + o.providerId() + "/public";
        assertThat(foundCourses(c)).hasSize(1);
        assertThat(foundProviders(c)).hasSize(1);
        assertThat(status(courseUrl)).isEqualTo(200);
        assertThat(status(providerUrl)).isEqualTo(200);

        String off = ok("POST", admin, A + "/providers/" + o.providerId() + "/deactivate", "{\"note\":\"Reported twice, under review\"}", 200);
        assertThat(read(off, "$.active")).isEqualTo("false");
        assertThat(read(off, "$.publiclyVisible")).isEqualTo("false");
        assertThat(read(off, "$.members.length()")).isEqualTo("2");
        assertThat(jdbc.queryForObject("select active from provider where id = ?::uuid", Boolean.class, o.providerId())).isFalse();

        // The public sees nothing: search, pages (the same 404 as for an unknown id), the beacons.
        assertThat(foundCourses(c)).isEmpty();
        assertThat(foundProviders(c)).isEmpty();
        assertThat(status(courseUrl)).isEqualTo(404);
        assertThat(code(courseUrl)).isEqualTo("COURSE_NOT_FOUND");
        assertThat(status(providerUrl)).isEqualTo(404);
        assertThat(mvc.perform(postJson("/api/v1/courses/" + c.courseId() + "/events/apply-start", "")).andReturn().getResponse().getStatus()).isEqualTo(404);
        // Chat: reading stays, sending is refused on both sides, a new thread is refused like for an unknown provider.
        ok("GET", family, uBase(family) + "/conversations/" + thread[0] + "/messages", null, 200);
        assertThat(errorCode("POST", family, uBase(family) + "/conversations/" + thread[0] + "/messages", "{\"body\":\"Still there?\"}", 409))
                .isEqualTo("CONVERSATION_UNAVAILABLE");
        assertThat(errorCode("POST", o.owner(), "/api/v1/providers/" + o.providerId() + "/conversations/" + thread[0] + "/messages", "{\"body\":\"Yes\"}", 409))
                .isEqualTo("CONVERSATION_UNAVAILABLE");
        Login newcomer = plainUser();
        assertThat(errorCode("POST", newcomer, uBase(newcomer) + "/conversations", toJson(Map.of("providerId", o.providerId(), "body", "Hi")), 404))
                .isEqualTo("PROVIDER_NOT_FOUND");
        // The managers still see their own provider, with the switch shown read only.
        assertThat(read(ok("GET", o.owner(), "/api/v1/providers/" + o.providerId(), null, 200), "$.active")).isEqualTo("false");

        // Logged, scoped to the provider; its own team sees it in the history with the note.
        List<Map<String, Object>> rows = logRows("ADMIN_PROVIDER_DEACTIVATED", o.providerId());
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("actor", admin.accountId()).containsEntry("actor_role", "ADMIN").containsEntry("provider", o.providerId());
        assertThat(rows.get(0).get("details").toString()).contains("Reported twice");
        String history = ok("GET", o.owner(), "/api/v1/providers/" + o.providerId() + "/activity?actorKind=ADMIN", null, 200);
        assertThat(read(history, "$.items[0].action")).isEqualTo("ADMIN_PROVIDER_DEACTIVATED");
        assertThat(read(history, "$.items[0].actor.kind")).isEqualTo("ADMIN");
        assertThat(history).doesNotContain(admin.accountId());

        assertThat(errorCode("POST", admin, A + "/providers/" + o.providerId() + "/deactivate", null, 409)).isEqualTo("PROVIDER_ALREADY_INACTIVE");
        assertThat(logRows("ADMIN_PROVIDER_DEACTIVATED", o.providerId())).hasSize(1);

        String on = ok("POST", admin, A + "/providers/" + o.providerId() + "/activate", null, 200);
        assertThat(read(on, "$.active")).isEqualTo("true");
        assertThat(read(on, "$.publiclyVisible")).isEqualTo("true");
        assertThat(foundCourses(c)).hasSize(1);
        assertThat(foundProviders(c)).hasSize(1);
        assertThat(status(courseUrl)).isEqualTo(200);
        assertThat(status(providerUrl)).isEqualTo(200);
        ok("POST", family, uBase(family) + "/conversations/" + thread[0] + "/messages", "{\"body\":\"Back again\"}", 201);
        assertThat(errorCode("POST", admin, A + "/providers/" + o.providerId() + "/activate", null, 409)).isEqualTo("PROVIDER_ALREADY_ACTIVE");
        assertThat(logRows("ADMIN_PROVIDER_ACTIVATED", o.providerId())).hasSize(1);
    }

    @Test
    void providerSwitchRefusesUnknownIdsUnknownFieldsAndALongNote() throws Exception {
        assertThat(errorCode("POST", admin, A + "/providers/" + random() + "/deactivate", null, 404)).isEqualTo("PROVIDER_NOT_FOUND");
        assertThat(errorCode("POST", admin, A + "/providers/" + random() + "/activate", null, 404)).isEqualTo("PROVIDER_NOT_FOUND");
        Club c = club();
        assertThat(errorCode("POST", admin, A + "/providers/" + c.org().providerId() + "/deactivate", "{\"active\":false}", 400)).isEqualTo("INVALID_REQUEST");
        assertThat(errorCode("POST", admin, A + "/providers/" + c.org().providerId() + "/deactivate", "{\"note\":\"" + "n".repeat(501) + "\"}", 400))
                .isEqualTo("VALIDATION_FAILED");
        assertThat(jdbc.queryForObject("select active from provider where id = ?::uuid", Boolean.class, c.org().providerId())).isTrue();
    }

    // ---------------------------------------------------------------- account suspension

    @Test
    void suspendingAnAccountLogsItOutEverywhereAndRefusesLoginUntilReactivated() throws Exception {
        String email = uniqueEmail();
        String session = registerVerifyAndLogin(email);
        String id = read(session, "$.accountId");
        String access = read(session, "$.accessToken");
        String refresh = read(session, "$.refreshToken");
        String secondDevice = read(login(email, PASSWORD).getResponse().getContentAsString(), "$.refreshToken");
        assertThat(mvc.perform(authed(getReq("/api/v1/accounts/" + id), access)).andReturn().getResponse().getStatus()).isEqualTo(200);
        int tokenVersion = count("select token_version from account where id = ?::uuid", id);

        String answer = ok("POST", admin, A + "/accounts/" + id + "/suspend", "{\"note\":\"Abuse, see report\"}", 200);
        assertThat(read(answer, "$.account.status")).isEqualTo("DISABLED");
        assertThat(read(answer, "$.account.id")).isEqualTo(id);
        assertThat(count("select token_version from account where id = ?::uuid", id)).isGreaterThan(tokenVersion);
        assertThat(count("select count(*) from refresh_token where account_id = ?::uuid and revoked_at is null", id)).isZero();

        // The access token, both refresh tokens and a new login are all refused.
        assertThat(mvc.perform(authed(getReq("/api/v1/accounts/" + id), access)).andReturn().getResponse().getStatus()).isEqualTo(401);
        for (String token : List.of(refresh, secondDevice)) {
            var r = mvc.perform(postJson("/api/v1/auth/refresh", json("refreshToken", token))).andReturn();
            assertThat(r.getResponse().getStatus()).isEqualTo(401);
            assertThat(read(r.getResponse().getContentAsString(), "$.code")).isEqualTo("INVALID_REFRESH_TOKEN");
        }
        var denied = login(email, PASSWORD);
        assertThat(denied.getResponse().getStatus()).isEqualTo(403);
        assertThat(read(denied.getResponse().getContentAsString(), "$.code")).isEqualTo("ACCOUNT_DISABLED");

        assertThat(errorCode("POST", admin, A + "/accounts/" + id + "/suspend", null, 409)).isEqualTo("ACCOUNT_ALREADY_SUSPENDED");
        List<Map<String, Object>> rows = logRows("ADMIN_ACCOUNT_SUSPENDED", id);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("actor", admin.accountId()).containsEntry("actor_role", "ADMIN").containsEntry("subject", id).containsEntry("target_type", "ACCOUNT");

        String back = ok("POST", admin, A + "/accounts/" + id + "/reactivate", null, 200);
        assertThat(read(back, "$.account.status")).isEqualTo("ACTIVE");
        assertThat(login(email, PASSWORD).getResponse().getStatus()).isEqualTo(200);
        // The old tokens stay dead: reactivating is not a way back into an old session.
        assertThat(mvc.perform(authed(getReq("/api/v1/accounts/" + id), access)).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(errorCode("POST", admin, A + "/accounts/" + id + "/reactivate", null, 409)).isEqualTo("ACCOUNT_NOT_SUSPENDED");
        assertThat(logRows("ADMIN_ACCOUNT_REACTIVATED", id)).hasSize(1);
    }

    @Test
    void anAdminCannotSuspendThemselvesOrAnotherAdminAndUnknownIdsAre404() throws Exception {
        Login otherAdmin = admin();
        assertThat(errorCode("POST", admin, A + "/accounts/" + admin.accountId() + "/suspend", null, 409)).isEqualTo("ADMIN_ACCOUNT_PROTECTED");
        assertThat(errorCode("POST", admin, A + "/accounts/" + otherAdmin.accountId() + "/suspend", null, 409)).isEqualTo("ADMIN_ACCOUNT_PROTECTED");
        assertThat(jdbc.queryForObject("select status from account where id = ?::uuid", String.class, otherAdmin.accountId())).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("select status from account where id = ?::uuid", String.class, admin.accountId())).isEqualTo("ACTIVE");
        // Both admins still work.
        ok("GET", otherAdmin, A + "/accounts/" + admin.accountId(), null, 200);
        assertThat(errorCode("POST", admin, A + "/accounts/" + random() + "/suspend", null, 404)).isEqualTo("ACCOUNT_NOT_FOUND");
        assertThat(errorCode("POST", admin, A + "/accounts/" + random() + "/reactivate", null, 404)).isEqualTo("ACCOUNT_NOT_FOUND");
        assertThat(count("select count(*) from activity_log where action = 'ADMIN_ACCOUNT_SUSPENDED' and target_id in (?::uuid, ?::uuid)",
                admin.accountId(), otherAdmin.accountId())).isZero();
    }

    @Test
    void suspendingEveryManagerOfAProviderHidesItWithoutTouchingTheSwitch() throws Exception {
        Club c = club();
        String url = "/api/v1/providers/" + c.org().providerId() + "/public";
        assertThat(status(url)).isEqualTo(200);
        ok("POST", admin, A + "/accounts/" + c.org().owner().accountId() + "/suspend", null, 200);
        assertThat(status(url)).isEqualTo(200); // the staff member is still active
        ok("POST", admin, A + "/accounts/" + c.org().staff().accountId() + "/suspend", null, 200);
        assertThat(status(url)).isEqualTo(404);
        assertThat(jdbc.queryForObject("select active from provider where id = ?::uuid", Boolean.class, c.org().providerId())).isTrue();
        ok("POST", admin, A + "/accounts/" + c.org().staff().accountId() + "/reactivate", null, 200);
        assertThat(status(url)).isEqualTo(200);
    }

    // ---------------------------------------------------------------- course

    @Test
    void unpublishingACourseTakesItDownToDraftAndKeepsEverythingElse() throws Exception {
        Club c = club();
        Org o = c.org();
        Login applicant = plainUser();
        String application = applicationId(submit(applicant, childBody(c.courseId(), "Ada", "Demir")));
        assertThat(foundCourses(c)).hasSize(1);

        String answer = ok("POST", admin, A + "/courses/" + c.courseId() + "/unpublish", "{\"note\":\"Misleading price\"}", 200);
        assertThat(read(answer, "$.status")).isEqualTo("DRAFT");
        assertThat(read(answer, "$.providerId")).isEqualTo(o.providerId());
        assertThat(jdbc.queryForObject("select status from course where id = ?::uuid", String.class, c.courseId())).isEqualTo("DRAFT");
        assertThat(jdbc.queryForObject("select published_at from course where id = ?::uuid", Object.class, c.courseId())).isNull();
        assertThat(foundCourses(c)).isEmpty();
        assertThat(status("/api/v1/courses/" + c.courseId() + "/public")).isEqualTo(404);
        // The provider sees a draft and the application is untouched.
        assertThat(read(ok("GET", o.owner(), "/api/v1/providers/" + o.providerId() + "/courses/" + c.courseId(), null, 200), "$.status")).isEqualTo("DRAFT");
        assertThat(jdbc.queryForObject("select status from application where id = ?::uuid", String.class, application)).isEqualTo("SUBMITTED");

        List<Map<String, Object>> rows = logRows("ADMIN_COURSE_UNPUBLISHED", c.courseId());
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("actor", admin.accountId()).containsEntry("actor_role", "ADMIN").containsEntry("provider", o.providerId());
        String history = ok("GET", o.staff(), "/api/v1/providers/" + o.providerId() + "/activity?actorKind=ADMIN", null, 200);
        assertThat(read(history, "$.items[0].action")).isEqualTo("ADMIN_COURSE_UNPUBLISHED");

        // Not published any more: 409. Archived, draft: 409. Unknown: 404.
        assertThat(errorCode("POST", admin, A + "/courses/" + c.courseId() + "/unpublish", null, 409)).isEqualTo("INVALID_COURSE_STATE");
        String archived = course(o, "ART", null);
        courseAction(o.owner(), o.providerId(), archived, "archive", 200);
        assertThat(errorCode("POST", admin, A + "/courses/" + archived + "/unpublish", null, 409)).isEqualTo("INVALID_COURSE_STATE");
        assertThat(errorCode("POST", admin, A + "/courses/" + random() + "/unpublish", null, 404)).isEqualTo("COURSE_NOT_FOUND");
        // The hold sticks: the provider cannot publish again, the course never shows publicly, and the provider sees why.
        String url = "/api/v1/providers/" + o.providerId() + "/courses/" + c.courseId();
        assertThat(errorCode("POST", o.owner(), url + "/publish", "", 409)).isEqualTo("COURSE_ON_ADMIN_HOLD");
        assertThat(errorCode("POST", o.staff(), url + "/publish", "", 409)).isEqualTo("COURSE_ON_ADMIN_HOLD");
        assertThat(foundCourses(c)).isEmpty();
        assertThat(status("/api/v1/courses/" + c.courseId() + "/public")).isEqualTo(404);
        String held = ok("GET", o.owner(), url, null, 200);
        assertThat(read(held, "$.onAdminHold")).isEqualTo("true");
        assertThat(read(held, "$.adminHoldNote")).isEqualTo("Misleading price");
        assertThat(read(ok("GET", o.staff(), url, null, 200), "$.onAdminHold")).isEqualTo("true");
        assertThat(jdbc.queryForObject("select admin_hold_at is not null from course where id = ?::uuid", Boolean.class, c.courseId())).isTrue();
        // An edit by the provider does not lift the hold, and a duplicate starts without one.
        ok("PUT", o.owner(), url, toJson(updateBody(held)), 200);
        assertThat(errorCode("POST", o.owner(), url + "/publish", "", 409)).isEqualTo("COURSE_ON_ADMIN_HOLD");
        String copy = read(ok("POST", o.owner(), url + "/duplicate", "", 201), "$.id");
        assertThat(read(ok("GET", o.owner(), "/api/v1/providers/" + o.providerId() + "/courses/" + copy, null, 200), "$.onAdminHold")).isEqualTo("false");

        // Release: not held is 409, unknown 404, the course stays a draft until the provider publishes it.
        assertThat(errorCode("POST", admin, A + "/courses/" + archived + "/release-hold", null, 409)).isEqualTo("COURSE_NOT_ON_HOLD");
        assertThat(errorCode("POST", admin, A + "/courses/" + random() + "/release-hold", null, 404)).isEqualTo("COURSE_NOT_FOUND");
        String released = ok("POST", admin, A + "/courses/" + c.courseId() + "/release-hold", "{\"note\":\"Price fixed\"}", 200);
        assertThat(read(released, "$.onAdminHold")).isEqualTo("false");
        assertThat(read(released, "$.status")).isEqualTo("DRAFT");
        assertThat(foundCourses(c)).isEmpty();
        assertThat(read(ok("GET", o.owner(), url, null, 200), "$.onAdminHold")).isEqualTo("false");
        assertThat(errorCode("POST", admin, A + "/courses/" + c.courseId() + "/release-hold", null, 409)).isEqualTo("COURSE_NOT_ON_HOLD");
        courseAction(o.owner(), o.providerId(), c.courseId(), "publish", 200);
        assertThat(foundCourses(c)).hasSize(1);
        assertThat(logRows("ADMIN_COURSE_HOLD_RELEASED", c.courseId())).hasSize(1);
        assertThat(logRows("ADMIN_COURSE_HOLD_RELEASED", c.courseId()).get(0)).containsEntry("actor", admin.accountId()).containsEntry("provider", o.providerId());
        // The admin can take it down again (a new hold).
        ok("POST", admin, A + "/courses/" + c.courseId() + "/unpublish", null, 200);
        assertThat(errorCode("POST", o.owner(), url + "/publish", "", 409)).isEqualTo("COURSE_ON_ADMIN_HOLD");
    }

    /** The provider's PUT is a full replace: send back what the response says, with the version. */
    private Map<String, Object> updateBody(String courseJson) {
        Map<String, Object> m = courseBody("ART", "Kurs " + newTag());
        m.put("version", Integer.parseInt(read(courseJson, "$.version")));
        return m;
    }

    // ---------------------------------------------------------------- message

    @Test
    void removingAMessageKeepsTheRowAndReplacesTheBody() throws Exception {
        Org o = org();
        Login user = plainUser();
        String[] thread = startThread(user, o, "I will say something rude");
        String reply = providerSays(o.owner(), o, thread[0], "A normal answer");
        spaceOut(List.of(thread[1], reply));
        String reportId = reportBy(o.owner(), "MESSAGE", thread[1], "Rude");

        String answer = ok("POST", admin, A + "/messages/" + thread[1] + "/remove", "{\"note\":\"Insult\"}", 200);
        assertThat(read(answer, "$.body")).isEqualTo("[removed by admin]");
        assertThat(read(answer, "$.conversationId")).isEqualTo(thread[0]);
        assertThat(count("select count(*) from message where conversation_id = ?::uuid", thread[0])).isEqualTo(2);
        assertThat(jdbc.queryForObject("select body from message where id = ?::uuid", String.class, thread[1])).isEqualTo("[removed by admin]");
        assertThat(jdbc.queryForObject("select body from message where id = ?::uuid", String.class, reply)).isEqualTo("A normal answer");
        // Both sides and the report detail see the marker; nobody sees the old text.
        String userView = ok("GET", user, uBase(user) + "/conversations/" + thread[0] + "/messages", null, 200);
        String providerView = ok("GET", o.owner(), "/api/v1/providers/" + o.providerId() + "/conversations/" + thread[0] + "/messages", null, 200);
        String detail = ok("GET", admin, "/api/v1/admin/reports/" + reportId, null, 200);
        for (String json : List.of(userView, providerView, detail)) {
            assertThat(json).contains("[removed by admin]").doesNotContain("something rude");
        }
        // The log names ids only, never the old text; a second removal is 409.
        List<Map<String, Object>> rows = logRows("ADMIN_MESSAGE_REMOVED", thread[1]);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("provider", o.providerId()).containsEntry("subject", user.accountId());
        assertThat(rows.get(0).get("details").toString()).doesNotContain("rude");
        assertThat(errorCode("POST", admin, A + "/messages/" + thread[1] + "/remove", null, 409)).isEqualTo("MESSAGE_ALREADY_REMOVED");
        assertThat(errorCode("POST", admin, A + "/messages/" + random() + "/remove", null, 404)).isEqualTo("MESSAGE_NOT_FOUND");
        // The thread still works and the sender stays recorded.
        ok("POST", user, uBase(user) + "/conversations/" + thread[0] + "/messages", "{\"body\":\"Sorry\"}", 201);
        assertThat(JsonPath.<Integer>read(ok("GET", admin, "/api/v1/admin/reports/" + reportId, null, 200), "$.target.message.after.length()")).isEqualTo(2);
        assertThat(UUID.fromString(thread[1])).isNotNull();
    }
}
