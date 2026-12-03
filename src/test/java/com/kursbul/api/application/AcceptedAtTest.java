package com.kursbul.api.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.kursbul.api.support.ApplicationTestBase;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MvcResult;

/**
 * {@code application.accepted_at} (V15, doc 09 Q63): set when the provider accepts, kept when the student leaves or is
 * removed, never set for applications that were not accepted, shown in the provider's detail and the member list, and
 * the backfill of the migration.
 */
class AcceptedAtTest extends ApplicationTestBase {

    private String kidName() {
        StringBuilder sb = new StringBuilder("Kid");
        for (char ch : newTag().toCharArray()) {
            sb.append((char) (Character.isDigit(ch) ? ch - 48 + 107 : ch));
        }
        return sb.toString();
    }

    private String members(Org org, String courseId) throws Exception {
        MvcResult r = mvc.perform(authed(getReq("/api/v1/providers/" + org.providerId() + "/courses/" + courseId + "/members"), org.owner().token())).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        return r.getResponse().getContentAsString();
    }

    private String acceptedAt(String applicationId) {
        return jdbc.queryForObject("select accepted_at::text from application where id = ?::uuid", String.class, applicationId);
    }

    @Test
    void theAcceptActionSetsItAndLeavingOrRemovalKeepsIt() throws Exception {
        Org org = org();
        String courseId = course(org, "ART", null);
        Login parent = plainUser();
        String app = applicationId(submit(parent, childBody(courseId, "Kid", kidName())));
        assertThat(read(act(org.owner(), org, app, "review"), "$.acceptedAt")).isEqualTo("null");
        assertThat(acceptedAt(app)).isNull();

        String accepted = act(org.owner(), org, app, "accept");
        assertThat(read(accepted, "$.status")).isEqualTo("ACCEPTED");
        String at = read(accepted, "$.acceptedAt");
        assertThat(at).isNotEqualTo("null");
        assertThat(java.time.Instant.parse(at)).isEqualTo(((Timestamp) jdbc.queryForObject("select accepted_at from application where id = ?::uuid", Timestamp.class, app)).toInstant());
        // The provider's detail and the applicant's own view show it, and the member list uses it.
        assertThat(read(mvc.perform(authed(getReq(providerBase(org) + app), org.owner().token())).andReturn().getResponse().getContentAsString(), "$.acceptedAt")).isEqualTo(at);
        assertThat(read(applicantGet(parent, app), "$.acceptedAt")).isEqualTo(at);
        assertThat(read(members(org, courseId), "$.items[0].acceptedAt")).isEqualTo(at);

        // Leaving keeps the time (and takes the student out of the member list).
        assertThat(applicantPost(parent, app, "leave").getResponse().getStatus()).isEqualTo(200);
        assertThat(read(applicantGet(parent, app), "$.acceptedAt")).isEqualTo(at);
        assertThat(read(members(org, courseId), "$.totalElements")).isEqualTo("0");

        // Removal keeps it too.
        Login other = plainUser();
        String app2 = applicationId(submit(other, childBody(courseId, "Kid", kidName())));
        act(org.owner(), org, app2, "accept");
        String at2 = acceptedAt(app2);
        assertThat(at2).isNotNull();
        act(org.owner(), org, app2, "remove");
        assertThat(acceptedAt(app2)).isEqualTo(at2);
    }

    @Test
    void applicationsThatWereNeverAcceptedHaveNone() throws Exception {
        Org org = org();
        String courseId = course(org, "ART", null);
        Login a = plainUser();
        String rejected = applicationId(submit(a, childBody(courseId, "Kid", kidName())));
        act(org.owner(), org, rejected, "reject");
        Login b = plainUser();
        String withdrawn = applicationId(submit(b, childBody(courseId, "Kid", kidName())));
        assertThat(applicantPost(b, withdrawn, "withdraw").getResponse().getStatus()).isEqualTo(200);
        assertThat(acceptedAt(rejected)).isNull();
        assertThat(acceptedAt(withdrawn)).isNull();
    }

    @Test
    void theMigrationBackfillsAcceptedLeftAndRemovedRowsFromUpdatedAtAndNothingElse() throws Exception {
        String sql = new String(new ClassPathResource("db/migration/V15__chat_reports_accepted_at.sql").getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String backfill = sql.lines().filter(l -> l.startsWith("update application set accepted_at")).findFirst().orElseThrow();

        Org org = org();
        String courseId = course(org, "ART", null);
        String accepted = newApplication(org, courseId, "accept");
        String secondAccepted = newApplication(org, courseId, "accept");
        String removed = newApplication(org, courseId, "accept");
        String rejected = newApplication(org, courseId, "reject");
        String submitted = newApplication(org, courseId, null);
        Login leaver = plainUser();
        // The "left" row: a real leave through the API.
        String leaving = applicationId(submit(leaver, childBody(courseId, "Kid", kidName())));
        act(org.owner(), org, leaving, "accept");
        assertThat(applicantPost(leaver, leaving, "leave").getResponse().getStatus()).isEqualTo(200);
        act(org.owner(), org, removed, "remove");
        List<String> all = List.of(accepted, secondAccepted, removed, rejected, submitted, leaving);

        // Pretend the column was just added: all empty, then run the migration's own statement.
        for (String id : all) {
            jdbc.update("update application set accepted_at = null where id = ?::uuid", id);
        }
        jdbc.update(backfill);
        for (String id : List.of(accepted, secondAccepted, removed, leaving)) {
            assertThat(jdbc.queryForObject("select accepted_at = updated_at from application where id = ?::uuid", Boolean.class, id)).as(id).isTrue();
        }
        assertThat(acceptedAt(rejected)).isNull();
        assertThat(acceptedAt(submitted)).isNull();
        assertThat(jdbc.queryForObject("select status from application where id = ?::uuid", String.class, leaving)).isEqualTo("LEFT");
        assertThat(jdbc.queryForObject("select status from application where id = ?::uuid", String.class, removed)).isEqualTo("REMOVED");
        // Running it again changes nothing.
        String before = acceptedAt(accepted);
        jdbc.update(backfill);
        assertThat(acceptedAt(accepted)).isEqualTo(before);
    }

    private String newApplication(Org org, String courseId, String action) throws Exception {
        Login u = plainUser();
        String app = applicationId(submit(u, childBody(courseId, "Kid", kidName())));
        if (action != null) {
            act(org.owner(), org, app, action);
        }
        return app;
    }
}
