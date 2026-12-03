package com.kursbul.api.admin;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.kursbul.api.support.AdminTestBase;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * The admin side of reports (API step 9b, doc 23): the queue (order and filters), the detail with the context of each target
 * type (a message only with its own thread), resolve and dismiss (only OPEN, no automatic action on the target) and the log.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminReportsTest extends AdminTestBase {

    private static final String BASE = "/api/v1/admin/reports";

    private Login admin;
    private Login reporter;
    private Org org;
    private String courseId;

    @BeforeEach
    void fixture() throws Exception {
        if (admin != null) {
            return;
        }
        admin = admin();
        reporter = plainUser();
        rename(reporter, "Reporter", "Fatma");
        org = org();
        courseId = course(org, "ART", null);
    }

    private void age(String reportId, int year, int day) {
        jdbc.update("update report set created_at = ? where id = ?::uuid", Timestamp.from(Instant.parse(year + "-01-" + String.format("%02d", day) + "T09:00:00Z")), reportId);
    }

    // ---------------------------------------------------------------- queue

    @Test
    void theQueueListsOpenReportsOldestFirstThenTheClosedOnesAndFiltersByStatusAndType() throws Exception {
        Login u1 = plainUser();
        Login u2 = plainUser();
        Login u3 = plainUser();
        String newest = reportBy(u1, "PROVIDER", org.providerId(), "Newest of mine");
        String oldest = reportBy(u2, "COURSE", courseId, "Oldest of mine");
        String middle = reportBy(u3, "PROVIDER", org.providerId(), "Middle of mine");
        String closed = reportBy(u1, "COURSE", courseId, "Closed early");
        age(oldest, 1999, 1);
        age(middle, 1999, 2);
        age(newest, 1999, 3);
        age(closed, 1998, 1); // the oldest of all, but closed: after every open report
        ok("POST", admin, BASE + "/" + closed + "/resolve", "{}", 200);

        List<String> all = allIds(admin, BASE);
        assertThat(all).containsSubsequence(oldest, middle, newest, closed);
        // No OPEN report after the first closed one.
        String statuses = ok("GET", admin, BASE + "?size=100", null, 200);
        List<String> firstPage = JsonPath.read(statuses, "$.items[*].status");
        boolean closedSeen = false;
        for (String s : firstPage) {
            closedSeen |= !s.equals("OPEN");
            assertThat(closedSeen && s.equals("OPEN")).isFalse();
        }

        List<String> open = allIds(admin, BASE + "?status=OPEN");
        assertThat(open).containsSubsequence(oldest, middle, newest).doesNotContain(closed);
        assertThat(allIds(admin, BASE + "?status=RESOLVED")).contains(closed).doesNotContain(oldest, middle, newest);
        assertThat(allIds(admin, BASE + "?status=DISMISSED")).doesNotContain(closed, oldest);
        List<String> courses = allIds(admin, BASE + "?targetType=COURSE");
        assertThat(courses).contains(oldest, closed).doesNotContain(middle, newest);
        assertThat(allIds(admin, BASE + "?targetType=PROVIDER&status=OPEN")).contains(middle, newest).doesNotContain(oldest, closed);

        String item = ok("GET", admin, BASE + "?status=OPEN&targetType=COURSE&size=100", null, 200);
        assertThat(item).contains(oldest);
        List<Map<String, Object>> mine0 = JsonPath.read(item, "$.items[?(@.id=='" + oldest + "')]");
        assertThat(mine0.get(0))
                .containsKeys("id", "targetType", "targetId", "status", "reason", "reporter", "createdAt", "resolvedAt");
        assertThat(read(item, "$.items[?(@.id=='" + oldest + "')].reason")).contains("Oldest of mine");
        // Page size and bad filters.
        assertThat(read(ok("GET", admin, BASE + "?size=1", null, 200), "$.size")).isEqualTo("1");
        assertThat(errorCode("GET", admin, BASE + "?status=NOPE", null, 400)).isEqualTo("INVALID_REQUEST");
        assertThat(errorCode("GET", admin, BASE + "?targetType=REVIEW&size=0", null, 400)).isEqualTo("VALIDATION_FAILED");
        // The queue does not write to the log (only single views do).
        assertThat(logRows("ADMIN_REPORT_VIEWED", oldest)).isEmpty();
    }

    // ---------------------------------------------------------------- detail per target type

    @Test
    void aMessageReportShowsFiveMessagesBeforeAndAfterFromThatThreadOnly() throws Exception {
        Login user = plainUser();
        rename(user, "Ayse", "Kaya");
        Login other = plainUser();
        rename(other, "Other", "Person");
        String[] thread = startThread(user, org, "m0 first");
        List<String> ids = new ArrayList<>(List.of(thread[1]));
        for (int i = 1; i <= 12; i++) {
            ids.add(i % 2 == 1 ? providerSays(org.owner(), org, thread[0], "m" + i + " from provider")
                    : userSays(user, thread[0], "m" + i + " from user"));
        }
        // A second thread of the same provider, whose messages must never show up in the window.
        String[] foreign = startThread(other, org, "FOREIGN-THREAD-TEXT first");
        String foreignReply = providerSays(org.owner(), org, foreign[0], "FOREIGN-THREAD-TEXT reply");
        spaceOut(ids);
        spaceOut(List.of(foreign[1], foreignReply)); // same timestamps as m0 and m1: they interleave in time with the reported window

        String reportId = reportBy(user, "MESSAGE", ids.get(6), "Rude");
        String detail = ok("GET", admin, BASE + "/" + reportId, null, 200);
        assertThat(read(detail, "$.targetType")).isEqualTo("MESSAGE");
        assertThat(read(detail, "$.status")).isEqualTo("OPEN");
        assertThat(read(detail, "$.reason")).isEqualTo("Rude");
        assertThat(read(detail, "$.reporter.name")).isEqualTo("Ayse Kaya");
        assertThat(read(detail, "$.reporter.accountId")).isEqualTo(user.accountId());
        assertThat(read(detail, "$.target.exists")).isEqualTo("true");
        assertThat(read(detail, "$.target.message.conversationId")).isEqualTo(thread[0]);
        assertThat(read(detail, "$.target.message.providerId")).isEqualTo(org.providerId());
        assertThat(read(detail, "$.target.message.user.name")).isEqualTo("Ayse Kaya");
        assertThat(read(detail, "$.target.message.reported.id")).isEqualTo(ids.get(6));
        assertThat(read(detail, "$.target.message.reported.body")).isEqualTo("m6 from user");
        assertThat(read(detail, "$.target.message.reported.side")).isEqualTo("USER");
        assertThat(read(detail, "$.target.message.reported.senderName")).isEqualTo("Ayse Kaya");
        List<String> before = JsonPath.read(detail, "$.target.message.before[*].id");
        List<String> after = JsonPath.read(detail, "$.target.message.after[*].id");
        assertThat(before).containsExactlyElementsOf(ids.subList(1, 6)); // oldest first
        assertThat(after).containsExactlyElementsOf(ids.subList(7, 12));
        assertThat(read(detail, "$.target.message.before[0].side")).isEqualTo("PROVIDER");
        assertThat(read(detail, "$.target.message.before[0].senderAccountId")).isEqualTo(org.owner().accountId());
        assertThat(detail).doesNotContain("FOREIGN-THREAD-TEXT");
        assertThat(detail).doesNotContain(other.accountId());

        // At the start of the thread there is nothing before; fewer than five after when the thread is short.
        String firstReport = reportBy(user, "MESSAGE", ids.get(0), "First one");
        String firstDetail = ok("GET", admin, BASE + "/" + firstReport, null, 200);
        assertThat((List<?>) JsonPath.read(firstDetail, "$.target.message.before")).isEmpty();
        assertThat((List<?>) JsonPath.read(firstDetail, "$.target.message.after")).hasSize(5);
        String lastReport = reportBy(user, "MESSAGE", ids.get(12), "Last one");
        String lastDetail = ok("GET", admin, BASE + "/" + lastReport, null, 200);
        assertThat((List<?>) JsonPath.read(lastDetail, "$.target.message.after")).isEmpty();
        assertThat((List<?>) JsonPath.read(lastDetail, "$.target.message.before")).hasSize(5);

        // Viewing is logged, with ids only (no text, no reason).
        List<Map<String, Object>> rows = logRows("ADMIN_REPORT_VIEWED", reportId);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("actor", admin.accountId()).containsEntry("actor_role", "ADMIN");
        assertThat(rows.get(0).get("details").toString()).doesNotContain("Rude").doesNotContain("m6");
    }

    @Test
    void aCourseReportAndAProviderReportShowTheirPublicInfoAndLinkIds() throws Exception {
        String courseReport = reportBy(reporter, "COURSE", courseId, "Wrong price");
        String detail = ok("GET", admin, BASE + "/" + courseReport, null, 200);
        assertThat(read(detail, "$.target.exists")).isEqualTo("true");
        assertThat(read(detail, "$.target.course.id")).isEqualTo(courseId);
        assertThat(read(detail, "$.target.course.providerId")).isEqualTo(org.providerId());
        assertThat(read(detail, "$.target.course.status")).isEqualTo("PUBLISHED");
        assertThat(read(detail, "$.target.course.type")).isEqualTo("ART");
        assertThat(read(detail, "$.target.course.publiclyVisible")).isEqualTo("true");
        assertThat(read(detail, "$.target.course.providerActive")).isEqualTo("true");
        assertThat(detail).doesNotContain("\"message\":{").doesNotContain("\"provider\":{");

        Org o2 = org();
        String providerReport = reportBy(reporter, "PROVIDER", o2.providerId(), "Fake club");
        String pd = ok("GET", admin, BASE + "/" + providerReport, null, 200);
        assertThat(read(pd, "$.target.provider.id")).isEqualTo(o2.providerId());
        assertThat(read(pd, "$.target.provider.providerType")).isEqualTo("CLUB");
        assertThat(read(pd, "$.target.provider.active")).isEqualTo("true");
        assertThat(read(pd, "$.target.provider.publiclyVisible")).isEqualTo("true");
        assertThat(read(pd, "$.target.provider.name")).startsWith("Club ");
        // The detail follows the target: switched off by hand, it says so.
        jdbc.update("update provider set active = false where id = ?::uuid", o2.providerId());
        String off = ok("GET", admin, BASE + "/" + providerReport, null, 200);
        assertThat(read(off, "$.target.provider.active")).isEqualTo("false");
        assertThat(read(off, "$.target.provider.publiclyVisible")).isEqualTo("false");
        // No email, phone or member data of the provider in the context.
        assertThat(pd).doesNotContain(o2.owner().email()).doesNotContain("0532");
    }

    @Test
    void aTargetThatIsGoneIsReportedAsGoneAndAMissingReporterIsNull() throws Exception {
        Org o3 = org();
        String c = course(o3, "ART", null);
        String r = reportBy(reporter, "COURSE", c, "Soon gone");
        jdbc.update("delete from course where id = ?::uuid", c);
        String detail = ok("GET", admin, BASE + "/" + r, null, 200);
        assertThat(read(detail, "$.target.exists")).isEqualTo("false");
        assertThat(read(detail, "$.targetId")).isEqualTo(c);

        jdbc.update("update report set reporter_account_id = null where id = ?::uuid", r);
        String noReporter = ok("GET", admin, BASE + "/" + r, null, 200);
        assertThat((Object) JsonPath.read(noReporter, "$.reporter")).isNull();
    }

    // ---------------------------------------------------------------- close

    @Test
    void resolveAndDismissCloseOnlyOpenReportsAndDoNothingToTheTarget() throws Exception {
        Org o = org();
        String c = course(o, "ART", null);
        String a = reportBy(reporter, "PROVIDER", o.providerId(), "Reason A");
        String b = reportBy(reporter, "COURSE", c, "Reason B");

        String resolved = ok("POST", admin, BASE + "/" + a + "/resolve", "{\"note\":\"  Checked, fixed with the club  \"}", 200);
        assertThat(read(resolved, "$.status")).isEqualTo("RESOLVED");
        assertThat(read(resolved, "$.resolvedAt")).isNotEqualTo("null");
        String dismissed = ok("POST", admin, BASE + "/" + b + "/dismiss", null, 200);
        assertThat(read(dismissed, "$.status")).isEqualTo("DISMISSED");

        Map<String, Object> row = jdbc.queryForMap("select status, resolved_by::text rb, resolved_at, resolution_note from report where id = ?::uuid", a);
        assertThat(row).containsEntry("status", "RESOLVED").containsEntry("rb", admin.accountId()).containsEntry("resolution_note", "Checked, fixed with the club");
        assertThat(row.get("resolved_at")).isNotNull();
        assertThat(jdbc.queryForObject("select resolution_note from report where id = ?::uuid", String.class, b)).isNull();
        // The detail shows who and the note.
        String detail = ok("GET", admin, BASE + "/" + a, null, 200);
        assertThat(read(detail, "$.resolutionNote")).isEqualTo("Checked, fixed with the club");
        assertThat(read(detail, "$.resolvedBy.accountId")).isEqualTo(admin.accountId());

        // Closing again, in either way: 409, nothing changes.
        assertThat(errorCode("POST", admin, BASE + "/" + a + "/resolve", "{}", 409)).isEqualTo("REPORT_NOT_OPEN");
        assertThat(errorCode("POST", admin, BASE + "/" + a + "/dismiss", "{}", 409)).isEqualTo("REPORT_NOT_OPEN");
        assertThat(errorCode("POST", admin, BASE + "/" + b + "/resolve", "{}", 409)).isEqualTo("REPORT_NOT_OPEN");
        assertThat(count("select count(*) from report where id = ?::uuid and status = 'RESOLVED'", a)).isEqualTo(1);

        // Closing is not an action on the target.
        assertThat(jdbc.queryForObject("select active from provider where id = ?::uuid", Boolean.class, o.providerId())).isTrue();
        assertThat(jdbc.queryForObject("select status from course where id = ?::uuid", String.class, c)).isEqualTo("PUBLISHED");

        // The log: ids and the target type only, never the note or the reason.
        List<Map<String, Object>> rows = logRows("ADMIN_REPORT_RESOLVED", a);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("actor", admin.accountId()).containsEntry("actor_role", "ADMIN").containsEntry("target_type", "REPORT");
        assertThat(rows.get(0).get("details").toString()).contains("PROVIDER").contains(o.providerId()).doesNotContain("Checked").doesNotContain("Reason A");
        assertThat(logRows("ADMIN_REPORT_DISMISSED", b)).hasSize(1);
        assertThat(logRows("ADMIN_REPORT_RESOLVED", b)).isEmpty();

        // The reporter sees the new status in their own list, and may report the same target again (the old one is closed).
        String mine = ok("GET", reporter, uBase(reporter) + "/reports?size=100", null, 200);
        assertThat(read(mine, "$.items[?(@.id=='" + a + "')].status")).contains("RESOLVED");
        assertThat(mine).doesNotContain("Checked");
        reportBy(reporter, "PROVIDER", o.providerId(), "Again");
    }

    @Test
    void theNoteIsAtMostFiveHundredCharactersAndUnknownFieldsAreRefused() throws Exception {
        String r = reportBy(plainUser(), "PROVIDER", org.providerId(), "Note limits");
        String tooLong = "{\"note\":\"" + "x".repeat(501) + "\"}";
        assertThat(errorCode("POST", admin, BASE + "/" + r + "/resolve", tooLong, 400)).isEqualTo("VALIDATION_FAILED");
        assertThat(errorCode("POST", admin, BASE + "/" + r + "/resolve", "{\"status\":\"DISMISSED\"}", 400)).isEqualTo("INVALID_REQUEST");
        assertThat(errorCode("POST", admin, BASE + "/" + r + "/resolve", "{\"resolvedBy\":\"" + reporter.accountId() + "\"}", 400)).isEqualTo("INVALID_REQUEST");
        assertThat(jdbc.queryForObject("select status from report where id = ?::uuid", String.class, r)).isEqualTo("OPEN");
        ok("POST", admin, BASE + "/" + r + "/resolve", "{\"note\":\"" + "y".repeat(500) + "\"}", 200);
        assertThat(jdbc.queryForObject("select length(resolution_note) from report where id = ?::uuid", Integer.class, r)).isEqualTo(500);
        // A blank note is no note.
        String r2 = reportBy(plainUser(), "PROVIDER", org.providerId(), "Blank note");
        ok("POST", admin, BASE + "/" + r2 + "/dismiss", "{\"note\":\"   \"}", 200);
        assertThat(jdbc.queryForObject("select resolution_note from report where id = ?::uuid", String.class, r2)).isNull();
    }

    @Test
    void unknownReportsAre404() throws Exception {
        String id = random();
        assertThat(errorCode("GET", admin, BASE + "/" + id, null, 404)).isEqualTo("REPORT_NOT_FOUND");
        assertThat(errorCode("POST", admin, BASE + "/" + id + "/resolve", "{}", 404)).isEqualTo("REPORT_NOT_FOUND");
        assertThat(errorCode("POST", admin, BASE + "/" + id + "/dismiss", "{}", 404)).isEqualTo("REPORT_NOT_FOUND");
        assertThat(errorCode("GET", admin, BASE + "/not-a-uuid", null, 400)).isEqualTo("INVALID_REQUEST");
    }
}
