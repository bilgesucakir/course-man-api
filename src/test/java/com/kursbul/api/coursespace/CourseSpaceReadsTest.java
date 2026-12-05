package com.kursbul.api.coursespace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.ApplicationTestBase;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.test.web.servlet.MvcResult;

/**
 * "x people read this" (doc 20): a member reading an announcement or event marks it read once, the provider side
 * (OWNER and STAFF) sees counts and never who, members see no counts, only accepted members can mark, the marks leave with
 * the item and the account, and the account's own marks are in its data export.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CourseSpaceReadsTest extends ApplicationTestBase {

    private Org org;

    @BeforeEach
    void fixture() throws Exception {
        if (org == null) {
            org = org();
        }
    }

    // ---------------------------------------------------------------- helpers

    private String space(String courseId) {
        return "/api/v1/providers/" + org.providerId() + "/courses/" + courseId;
    }

    private String mine(Login who, String courseId) {
        return "/api/v1/accounts/" + who.accountId() + "/courses/" + courseId;
    }

    private String getAs(Login who, String url) throws Exception {
        MvcResult r = mvc.perform(authed(get(url), who.token())).andReturn();
        assertThat(r.getResponse().getStatus()).as(url + " " + r.getResponse().getContentAsString()).isEqualTo(200);
        return r.getResponse().getContentAsString();
    }

    private MvcResult postRead(Login who, String url) throws Exception {
        return mvc.perform(authed(post(url), who.token())).andReturn();
    }

    private Login member(String courseId) throws Exception {
        Login parent = plainUser();
        accept(parent, courseId);
        return parent;
    }

    private String accept(Login parent, String courseId) throws Exception {
        String id = applicationId(submit(parent, childBody(courseId, "Kid", kidName())));
        act(org.owner(), org, id, "accept");
        return id;
    }

    /** A letters-only last name (names allow no digits). */
    private static String kidName() {
        StringBuilder sb = new StringBuilder("Kid");
        for (char ch : newTag().toCharArray()) {
            sb.append((char) (Character.isDigit(ch) ? ch - 48 + 107 : ch));
        }
        return sb.toString();
    }

    private String announcement(String courseId, String title) throws Exception {
        return read(created(org.owner(), space(courseId) + "/announcements", "{\"title\":\"" + title + "\",\"body\":\"Body of " + title + "\"}"), "$.id");
    }

    private String event(String courseId, String title) throws Exception {
        return read(created(org.owner(), space(courseId) + "/events",
                "{\"title\":\"" + title + "\",\"startsAt\":\"" + Instant.now().plus(10, ChronoUnit.DAYS) + "\"}"), "$.id");
    }

    private String created(Login who, String url, String body) throws Exception {
        MvcResult r = postAs(who, url, body);
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return r.getResponse().getContentAsString();
    }

    private int readCount(Login staffSide, String courseId, String kind, String id) throws Exception {
        return JsonPath.<Integer>read(getAs(staffSide, space(courseId) + "/" + kind + "/" + id), "$.readCount");
    }

    private int audience(Login staffSide, String courseId, String kind, String id) throws Exception {
        return JsonPath.<Integer>read(getAs(staffSide, space(courseId) + "/" + kind + "/" + id), "$.audienceCount");
    }

    private int rows(String table, String accountId) {
        return jdbc.queryForObject("select count(*) from " + table + " where account_id = ?::uuid", Integer.class, accountId);
    }

    // ---------------------------------------------------------------- marking

    @Test
    void openingTheDetailMarksItReadOnceEvenIfOpenedTwice() throws Exception {
        String c = course(org, "ART", null);
        Login m1 = member(c);
        Login m2 = member(c);
        String ann = announcement(c, "Hello");
        String evt = event(c, "Open day");
        assertThat(readCount(org.owner(), c, "announcements", ann)).isZero();
        assertThat(audience(org.owner(), c, "announcements", ann)).isEqualTo(2);

        // Listing does not mark anything; opening the detail does, once.
        getAs(m1, mine(m1, c) + "/announcements");
        getAs(m1, mine(m1, c) + "/events");
        assertThat(rows("announcement_read", m1.accountId())).isZero();
        getAs(m1, mine(m1, c) + "/announcements/" + ann);
        Instant first = jdbc.queryForObject("select read_at from announcement_read where announcement_id = ?::uuid and account_id = ?::uuid",
                java.sql.Timestamp.class, ann, m1.accountId()).toInstant();
        getAs(m1, mine(m1, c) + "/announcements/" + ann);
        assertThat(rows("announcement_read", m1.accountId())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select read_at from announcement_read where announcement_id = ?::uuid and account_id = ?::uuid",
                java.sql.Timestamp.class, ann, m1.accountId()).toInstant()).as("the first reading time is kept").isEqualTo(first);
        assertThat(readCount(org.owner(), c, "announcements", ann)).isEqualTo(1);

        getAs(m1, mine(m1, c) + "/events/" + evt);
        getAs(m1, mine(m1, c) + "/events/" + evt);
        assertThat(rows("event_read", m1.accountId())).isEqualTo(1);
        assertThat(readCount(org.owner(), c, "events", evt)).isEqualTo(1);

        // The explicit mark, for lists that show the whole text: 204 every time, still once per account.
        for (int i = 0; i < 2; i++) {
            assertThat(postRead(m2, mine(m2, c) + "/announcements/" + ann + "/read").getResponse().getStatus()).isEqualTo(204);
            assertThat(postRead(m2, mine(m2, c) + "/events/" + evt + "/read").getResponse().getStatus()).isEqualTo(204);
        }
        assertThat(rows("announcement_read", m2.accountId())).isEqualTo(1);
        assertThat(readCount(org.owner(), c, "announcements", ann)).isEqualTo(2);
        assertThat(readCount(org.owner(), c, "events", evt)).isEqualTo(2);
        assertThat(audience(org.owner(), c, "events", evt)).isEqualTo(2);
    }

    @Test
    void theProviderSeesCountsPerItemInListsOwnerAndStaffAlikeAndNeverWho() throws Exception {
        String c = course(org, "MUSIC", null);
        Login m1 = member(c);
        Login m2 = member(c);
        member(c);
        String a1 = announcement(c, "One");
        String a2 = announcement(c, "Two");
        String e1 = event(c, "First event");
        String e2 = event(c, "Second event");
        postRead(m1, mine(m1, c) + "/announcements/" + a1 + "/read");
        postRead(m2, mine(m2, c) + "/announcements/" + a1 + "/read");
        postRead(m2, mine(m2, c) + "/events/" + e2 + "/read");

        for (Login side : List.of(org.owner(), org.staff())) {
            String announcements = getAs(side, space(c) + "/announcements");
            assertThat(JsonPath.<List<Integer>>read(announcements, "$.items[?(@.id=='" + a1 + "')].readCount")).containsExactly(2);
            assertThat(JsonPath.<List<Integer>>read(announcements, "$.items[?(@.id=='" + a2 + "')].readCount")).containsExactly(0);
            assertThat(JsonPath.<List<Integer>>read(announcements, "$.items[*].audienceCount")).containsOnly(3);
            String events = getAs(side, space(c) + "/events");
            assertThat(JsonPath.<List<Integer>>read(events, "$.items[?(@.id=='" + e1 + "')].readCount")).containsExactly(0);
            assertThat(JsonPath.<List<Integer>>read(events, "$.items[?(@.id=='" + e2 + "')].readCount")).containsExactly(1);
            assertThat(JsonPath.<List<Integer>>read(events, "$.items[*].audienceCount")).containsOnly(3);
            // Only numbers: no account, no name, no list of readers.
            for (String body : List.of(announcements, events)) {
                assertThat(body).doesNotContain(m1.accountId()).doesNotContain(m2.accountId()).doesNotContain(m1.email()).doesNotContain(m2.email())
                        .doesNotContain("readers").doesNotContain("readBy").doesNotContain("accounts");
            }
        }
        // The detail, and the answer of a new announcement, carry the counts too.
        assertThat(readCount(org.staff(), c, "announcements", a1)).isEqualTo(2);
        String made = created(org.staff(), space(c) + "/announcements", "{\"title\":\"Fresh\",\"body\":\"New\"}");
        assertThat(JsonPath.<Integer>read(made, "$.readCount")).isZero();
        assertThat(JsonPath.<Integer>read(made, "$.audienceCount")).isEqualTo(3);
        String updated = mvc.perform(authed(putJson(space(c) + "/announcements/" + a1, "{\"title\":\"One!\",\"body\":\"Edited\"}"), org.owner().token())).andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<Integer>read(updated, "$.readCount")).isEqualTo(2);
    }

    @Test
    void membersSeeNoCountsAnywhere() throws Exception {
        String c = course(org, "ART", null);
        Login m = member(c);
        String ann = announcement(c, "Quiet");
        String evt = event(c, "Quiet event");
        for (String url : List.of(mine(m, c) + "/announcements", mine(m, c) + "/announcements/" + ann, mine(m, c) + "/events",
                mine(m, c) + "/events/" + evt, "/api/v1/accounts/" + m.accountId() + "/events")) {
            assertThat(getAs(m, url)).as(url).doesNotContain("readCount").doesNotContain("audienceCount");
        }
    }

    @Test
    void onlyAnAcceptedMemberCanMarkAndNothingIsStoredForOthers() throws Exception {
        String c = course(org, "ART", null);
        String other = course(org, "ART", null);
        Login m = member(c);
        String ann = announcement(c, "Members only");
        String evt = event(c, "Members event");
        String foreignAnn = announcement(other, "Another course");

        Login stranger = plainUser();
        Login pending = plainUser();
        submit(pending, childBody(c, "Kid", kidName()));
        Login left = plainUser();
        String leftApp = accept(left, c);
        assertThat(applicantPost(left, leftApp, "leave").getResponse().getStatus()).isEqualTo(200);
        for (Login who : List.of(stranger, pending, left)) {
            for (String path : List.of("/announcements/" + ann + "/read", "/events/" + evt + "/read")) {
                MvcResult r = postRead(who, mine(who, c) + path);
                assertThat(r.getResponse().getStatus()).as(path).isEqualTo(404);
                assertThat(read(r.getResponse().getContentAsString(), "$.code")).isEqualTo("COURSE_NOT_FOUND");
            }
            // The detail route of a non-member marks nothing either.
            assertThat(mvc.perform(authed(get(mine(who, c) + "/announcements/" + ann), who.token())).andReturn().getResponse().getStatus()).isEqualTo(404);
            assertThat(rows("announcement_read", who.accountId()) + rows("event_read", who.accountId())).isZero();
        }
        // A member cannot mark an item of another course, nor one that does not exist: the same 404 as for a missing item.
        MvcResult wrong = postRead(m, mine(m, c) + "/announcements/" + foreignAnn + "/read");
        assertThat(wrong.getResponse().getStatus()).isEqualTo(404);
        assertThat(read(wrong.getResponse().getContentAsString(), "$.code")).isEqualTo("ANNOUNCEMENT_NOT_FOUND");
        assertThat(read(postRead(m, mine(m, c) + "/events/" + java.util.UUID.randomUUID() + "/read").getResponse().getContentAsString(), "$.code")).isEqualTo("EVENT_NOT_FOUND");
        // Nobody can mark for another account; the provider side has no such route.
        MvcResult forOther = postRead(stranger, mine(m, c) + "/announcements/" + ann + "/read");
        assertThat(forOther.getResponse().getStatus()).isEqualTo(403);
        assertThat(postRead(org.owner(), mine(m, c) + "/announcements/" + ann + "/read").getResponse().getStatus()).isEqualTo(403);
        assertThat(postRead(org.owner(), space(c) + "/announcements/" + ann + "/read").getResponse().getStatus()).isIn(404, 405);
        assertThat(rows("announcement_read", m.accountId())).isZero();
        assertThat(mvc.perform(post(mine(m, c) + "/announcements/" + ann + "/read")).andReturn().getResponse().getStatus()).isEqualTo(401);
        // Reading as the staff never counts as a member read.
        getAs(org.owner(), space(c) + "/announcements/" + ann);
        assertThat(readCount(org.owner(), c, "announcements", ann)).isZero();
    }

    @Test
    void aMemberWhoLeftNoLongerCountsAndTheMarkStaysForTheirExport() throws Exception {
        String c = course(org, "ART", null);
        Login stays = member(c);
        Login leaves = plainUser();
        String leavesApp = accept(leaves, c);
        String ann = announcement(c, "Both read");
        postRead(stays, mine(stays, c) + "/announcements/" + ann + "/read");
        postRead(leaves, mine(leaves, c) + "/announcements/" + ann + "/read");
        assertThat(readCount(org.owner(), c, "announcements", ann)).isEqualTo(2);
        assertThat(audience(org.owner(), c, "announcements", ann)).isEqualTo(2);

        applicantPost(leaves, leavesApp, "leave");
        assertThat(readCount(org.owner(), c, "announcements", ann)).as("never more readers than members").isEqualTo(1);
        assertThat(audience(org.owner(), c, "announcements", ann)).isEqualTo(1);
        assertThat(rows("announcement_read", leaves.accountId())).isEqualTo(1);
    }

    // ---------------------------------------------------------------- deleting

    @Test
    void marksLeaveWithTheItemAndTheAccount() throws Exception {
        String c = course(org, "ART", null);
        Login m = member(c);
        Login gone = plainUser();
        accept(gone, c);
        String ann = announcement(c, "To delete");
        String evt = event(c, "To delete");
        String annKept = announcement(c, "Kept");
        for (Login who : List.of(m, gone)) {
            postRead(who, mine(who, c) + "/announcements/" + ann + "/read");
            postRead(who, mine(who, c) + "/events/" + evt + "/read");
            postRead(who, mine(who, c) + "/announcements/" + annKept + "/read");
        }
        assertThat(jdbc.queryForObject("select count(*) from announcement_read where announcement_id = ?::uuid", Integer.class, ann)).isEqualTo(2);

        // The item: its marks go.
        assertThat(mvc.perform(authed(delete(space(c) + "/announcements/" + ann), org.owner().token())).andReturn()
                .getResponse().getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("select count(*) from announcement_read where announcement_id = ?::uuid", Integer.class, ann)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from event_read where event_id = ?::uuid", Integer.class, evt)).isEqualTo(2);

        // The account: its marks go, the other account's stay.
        assertThat(mvc.perform(authed(deleteJson("/api/v1/accounts/" + gone.accountId(), json("password", PASSWORD)), gone.token())).andReturn()
                .getResponse().getStatus()).isEqualTo(204);
        assertThat(rows("announcement_read", gone.accountId()) + rows("event_read", gone.accountId())).isZero();
        assertThat(rows("announcement_read", m.accountId())).isEqualTo(1);
        assertThat(rows("event_read", m.accountId())).isEqualTo(1);
    }

    // ---------------------------------------------------------------- data export

    @Test
    void theDataExportHoldsTheOwnMarksOnly() throws Exception {
        String c = course(org, "ART", null);
        Login m = member(c);
        Login other = member(c);
        String ann = announcement(c, "Exported");
        String evt = event(c, "Exported event");
        postRead(m, mine(m, c) + "/announcements/" + ann + "/read");
        postRead(m, mine(m, c) + "/events/" + evt + "/read");
        postRead(other, mine(other, c) + "/announcements/" + ann + "/read");

        String body = getAs(m, "/api/v1/accounts/" + m.accountId() + "/data-export");
        assertThat(JsonPath.<List<String>>read(body, "$.courseSpaceReads[?(@.itemId=='" + ann + "')].itemType")).containsExactly("ANNOUNCEMENT");
        assertThat(JsonPath.<List<String>>read(body, "$.courseSpaceReads[?(@.itemId=='" + evt + "')].itemType")).containsExactly("EVENT");
        assertThat(JsonPath.<Integer>read(body, "$.courseSpaceReads.length()")).isEqualTo(2);
        assertThat(JsonPath.<List<String>>read(body, "$.courseSpaceReads[*].readAt")).allSatisfy(t -> assertThat(t).isNotBlank());

        // Someone with no marks gets an empty list, and the count is in the activity log without any value.
        Login none = plainUser();
        assertThat(JsonPath.<List<Object>>read(getAs(none, "/api/v1/accounts/" + none.accountId() + "/data-export"), "$.courseSpaceReads")).isEmpty();
        assertThat(jdbc.queryForObject("select details::text from activity_log where action = 'ACCOUNT_DATA_EXPORTED' and actor_account_id = ?::uuid "
                + "order by occurred_at desc limit 1", String.class, m.accountId())).containsPattern("\"courseSpaceReads\": ?2").doesNotContain(ann);
    }
}
