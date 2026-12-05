package com.kursbul.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.kursbul.api.entity.account.enums.AccountLanguage;
import com.kursbul.api.entity.account.enums.OneTimeCodePurpose;
import com.kursbul.api.mail.ApplicationNoticeEmail;
import com.kursbul.api.mail.EmailTemplates;
import com.kursbul.api.support.ApplicationTestBase;
import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** account.language (doc 13, doc 17): default, profile read and update, and the language each email is written in. */
class AccountLanguageTest extends ApplicationTestBase {

    private MvcResult putProfile(Login who, String body) throws Exception {
        return mvc.perform(authed(putJson("/api/v1/accounts/" + who.accountId() + "/profile", body), who.token())).andReturn();
    }

    private String getAccount(Login who) throws Exception {
        return mvc.perform(authed(getReq("/api/v1/accounts/" + who.accountId()), who.token())).andReturn().getResponse().getContentAsString();
    }

    @Test
    void newAccountsAreTurkishAndTheProfileUpdateSwitchesAndKeepsTheLanguage() throws Exception {
        Login u = plainUser();
        assertThat(read(getAccount(u), "$.language")).isEqualTo("TR");

        MvcResult en = putProfile(u, json("firstName", "Test", "lastName", "Person", "language", "EN"));
        assertThat(en.getResponse().getStatus()).as(en.getResponse().getContentAsString()).isEqualTo(200);
        assertThat(read(en.getResponse().getContentAsString(), "$.language")).isEqualTo("EN");
        assertThat(jdbc.queryForObject("select language from account where id = ?::uuid", String.class, u.accountId())).isEqualTo("EN");
        // No language in the body keeps the current one.
        assertThat(read(putProfile(u, json("firstName", "Test", "lastName", "Other")).getResponse().getContentAsString(), "$.language")).isEqualTo("EN");
        assertThat(read(getAccount(u), "$.language")).isEqualTo("EN");
        // The log says that the language changed, and only that.
        assertThat(jdbc.queryForObject("select count(*) from activity_log where action = 'ACCOUNT_PROFILE_UPDATED' and subject_account_id = ?::uuid and details::text like '%language%'",
                Integer.class, u.accountId())).isGreaterThanOrEqualTo(1);
    }

    @Test
    void onlyTrAndEnAreAccepted() throws Exception {
        Login u = plainUser();
        for (String bad : new String[] {"DE", "tr", "", "\"x\""}) {
            assertThat(putProfile(u, json("firstName", "Test", "lastName", "Person", "language", bad)).getResponse().getStatus()).as(bad).isEqualTo(400);
        }
        assertThat(read(getAccount(u), "$.language")).isEqualTo("TR");
    }

    @Test
    void theTemplatesAreOneLanguageForAnAccountAndBilingualWithoutOne() {
        for (OneTimeCodePurpose purpose : OneTimeCodePurpose.values()) {
            String tr = EmailTemplates.body(purpose, "123456", AccountLanguage.TR);
            String en = EmailTemplates.body(purpose, "123456", AccountLanguage.EN);
            String both = EmailTemplates.body(purpose, "123456", null);
            assertThat(tr).as(purpose + " TR").isNotEqualTo(en).contains("123456");
            assertThat(en).as(purpose + " EN").contains("123456");
            assertThat(both).as(purpose + " both").contains(tr.replace("\n\nKursbul", "")).contains(en.replace("\n\nKursbul", ""));
            assertThat(tr).doesNotContain(en);
            assertThat(en).doesNotContain(tr);
            assertThat(EmailTemplates.subject(purpose, AccountLanguage.TR)).isNotEqualTo(EmailTemplates.subject(purpose, AccountLanguage.EN));
            assertThat(EmailTemplates.subject(purpose, null)).contains(EmailTemplates.subject(purpose, AccountLanguage.TR)).contains(EmailTemplates.subject(purpose, AccountLanguage.EN));
        }
        YearMonth month = YearMonth.of(2026, 11);
        assertThat(EmailTemplates.monthlySummaryBody(month, AccountLanguage.TR)).isNotEqualTo(EmailTemplates.monthlySummaryBody(month, AccountLanguage.EN));
        assertThat(EmailTemplates.invitationSubject(AccountLanguage.TR)).isNotEqualTo(EmailTemplates.invitationSubject(AccountLanguage.EN));
        assertThat(EmailTemplates.invitationSubject(null)).contains(EmailTemplates.invitationSubject(AccountLanguage.TR));
        assertThat(EmailTemplates.maskEmail("someone@example.com")).isEqualTo("s***@e***.com");
    }

    @Test
    void codeMailsFollowTheAccountLanguageButSignUpStaysBilingual() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        // No language is known for the sign-up code of a new address (and an unverified account cannot choose one).
        assertThat(mail.lastCodeEmail(email, OneTimeCodePurpose.VERIFY_EMAIL).orElseThrow().language()).isNull();

        Login u = plainUser();
        putProfile(u, json("firstName", "Test", "lastName", "Person", "language", "EN"));
        mvc.perform(postJson("/api/v1/auth/password-reset/request", json("email", u.email()))).andReturn();
        assertThat(mail.lastCodeEmail(u.email(), OneTimeCodePurpose.RESET_PASSWORD).orElseThrow().language()).isEqualTo(AccountLanguage.EN);

        Login tr = plainUser();
        mvc.perform(postJson("/api/v1/auth/password-reset/request", json("email", tr.email()))).andReturn();
        assertThat(mail.lastCodeEmail(tr.email(), OneTimeCodePurpose.RESET_PASSWORD).orElseThrow().language()).isEqualTo(AccountLanguage.TR);
    }

    @Test
    void applicationNoticesGoOutInTheLanguageOfTheRecipientAccount() throws Exception {
        Org org = org();
        String course = course(org, "ART", null);
        Login en = plainUser();
        putProfile(en, json("firstName", "Test", "lastName", "Person", "language", "EN"));
        Login tr = plainUser();
        submit(en, childBody(course, "Ada", "Test"));
        submit(tr, childBody(course, "Ece", "Test"));
        assertThat(mail.notices(en.email()).get(0).language()).isEqualTo(AccountLanguage.EN);
        assertThat(mail.notices(tr.email()).get(0).language()).isEqualTo(AccountLanguage.TR);
        assertThat(mail.notices(org.owner().email())).allSatisfy(n -> assertThat(n.language()).isEqualTo(AccountLanguage.TR));
        assertThat(mail.noticeCount(en.email(), ApplicationNoticeEmail.Kind.SUBMITTED)).isEqualTo(1);
    }

    @Test
    void anInvitationUsesTheLanguageOfAnExistingAccountAndStaysBilingualForAStranger() throws Exception {
        Org org = org();
        Login existing = plainUser();
        putProfile(existing, json("firstName", "Test", "lastName", "Person", "language", "EN"));
        String url = "/api/v1/providers/" + org.providerId() + "/invitations";
        String stranger = uniqueEmail();
        for (String to : new String[] {existing.email(), stranger}) {
            MvcResult r = mvc.perform(authed(postJson(url, toJson(Map.of("email", to, "role", "STAFF"))), org.owner().token())).andReturn();
            assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isIn(200, 201, 202);
        }
        assertThat(mail.invitations(existing.email()).get(0).language()).isEqualTo(AccountLanguage.EN);
        assertThat(mail.invitations(stranger).get(0).language()).isNull();
    }
}
