package com.kursbul.api.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kursbul.api.support.ProviderTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** API step 4: profile (names, phone, home location) and branch interests of a user. */
class UserProfileTest extends ProviderTestBase {

    // ---------------------------------------------------------------- helpers

    private static String url(Login who) {
        return "/api/v1/accounts/" + who.accountId();
    }

    private MvcResult putProfile(Login who, String body) throws Exception {
        return mvc.perform(authed(putJson(url(who) + "/profile", body), who.token())).andReturn();
    }

    private static String profile(String first, String last, String phone, Integer city, Integer district, Integer neighborhood) {
        return "{\"firstName\":" + q(first) + ",\"lastName\":" + q(last) + ",\"phone\":" + q(phone)
                + ",\"homeCityId\":" + city + ",\"homeDistrictId\":" + district + ",\"homeNeighborhoodId\":" + neighborhood + "}";
    }

    private static String q(String s) {
        return s == null ? "null" : "\"" + s + "\"";
    }

    private int cityOf(int districtId) {
        return jdbc.queryForObject("select city_id from district where id = ?", Integer.class, districtId);
    }

    private int neighborhoodIn(int districtId) {
        return jdbc.queryForObject("select id from neighborhood where district_id = ? order by id limit 1", Integer.class, districtId);
    }

    private void assertPhoneStored(Login who, String expected) {
        assertThat(jdbc.queryForObject("select phone from account where id = ?::uuid", String.class, who.accountId())).isEqualTo(expected);
    }

    private List<Integer> activeBranches(int n) {
        return jdbc.queryForList("select id from branch where active order by id limit " + n, Integer.class);
    }

    private MvcResult putInterests(Login who, String body) throws Exception {
        return mvc.perform(authed(putJson(url(who) + "/branch-interests", body), who.token())).andReturn();
    }

    private static String ids(List<Integer> ids) {
        return "{\"branchIds\":" + ids + "}";
    }

    // ---------------------------------------------------------------- profile

    @Test
    void newAccountHasNoPhoneAndNoHomeLocation() throws Exception {
        Login u = plainUser();
        mvc.perform(authed(get(url(u)), u.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.homeCityId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.homeDistrictName").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.homeNeighborhoodId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.email").value(u.email()));
    }

    @Test
    void profileUpdateSetsNamesPhoneAndHomeLocationAndShowsThemOnGet() throws Exception {
        Login u = plainUser();
        int d = districtId(34, 0);
        int city = cityOf(d);
        int n = neighborhoodIn(d);
        mvc.perform(authed(putJson(url(u) + "/profile", profile("  Ayşe   Nur ", "Yılmaz", "0532 123 45 67", city, d, n)), u.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ayşe Nur"))
                .andExpect(jsonPath("$.lastName").value("Yılmaz"))
                .andExpect(jsonPath("$.phone").value("+905321234567"))
                .andExpect(jsonPath("$.homeCityId").value(city))
                .andExpect(jsonPath("$.homeCityName").value("İstanbul"))
                .andExpect(jsonPath("$.homeDistrictId").value(d))
                .andExpect(jsonPath("$.homeDistrictName").isNotEmpty())
                .andExpect(jsonPath("$.homeNeighborhoodId").value(n))
                .andExpect(jsonPath("$.homeNeighborhoodName").isNotEmpty())
                // Not editable here and unchanged.
                .andExpect(jsonPath("$.email").value(u.email()))
                .andExpect(jsonPath("$.birthDate").value("1990-05-17"))
                .andExpect(jsonPath("$.accountType").value("USER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(authed(get(url(u)), u.token())).andExpect(jsonPath("$.phone").value("+905321234567"))
                .andExpect(jsonPath("$.homeDistrictId").value(d));
    }

    @Test
    void profileUpdateIsAFullReplaceSoLeavingOutPhoneAndLocationClearsThem() throws Exception {
        Login u = plainUser();
        int d = districtId(34, 0);
        assertThat(putProfile(u, profile("Ali", "Veli", "5321234567", cityOf(d), d, null)).getResponse().getStatus()).isEqualTo(200);
        assertPhoneStored(u, "+905321234567");

        MvcResult r = putProfile(u, "{\"firstName\":\"Ali\",\"lastName\":\"Veli\"}");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertPhoneStored(u, null);
        assertThat(jdbc.queryForObject("select home_city_id is null and home_district_id is null and home_neighborhood_id is null from account where id = ?::uuid",
                Boolean.class, u.accountId())).isTrue();
        mvc.perform(authed(get(url(u)), u.token())).andExpect(jsonPath("$.homeCityName").value(org.hamcrest.Matchers.nullValue()));

        // Blank phone clears it too.
        putProfile(u, profile("Ali", "Veli", "0533 111 22 33", null, null, null));
        assertPhoneStored(u, "+905331112233");
        putProfile(u, profile("Ali", "Veli", "   ", null, null, null));
        assertPhoneStored(u, null);
    }

    @Test
    void phoneIsNormalisedToOneFormat() throws Exception {
        Login u = plainUser();
        for (String raw : new String[]{"0532 123 45 67", "+90 532 123 4567", "5321234567", "05321234567", "+90 (532) 123-45-67", "0090 532 123 45 67",
                "90 532 123 45 67"}) {
            MvcResult r = putProfile(u, profile("Ali", "Veli", raw, null, null, null));
            assertThat(r.getResponse().getStatus()).as(raw).isEqualTo(200);
            assertPhoneStored(u, "+905321234567");
        }
    }

    @Test
    void invalidPhonesAreRefusedAndNothingChanges() throws Exception {
        Login u = plainUser();
        assertThat(putProfile(u, profile("Ali", "Veli", "0532 123 45 67", null, null, null)).getResponse().getStatus()).isEqualTo(200);
        for (String raw : new String[]{"abc", "12345", "0532 123 45", "+44 7911 123456", "+1 202 555 0143", "0212 123 45 67", "05321234567890123",
                "<script>", "0532 123 45 6a", "+90 432 123 45 67 99"}) {
            MvcResult r = putProfile(u, profile("Changed", "Name", raw, null, null, null));
            assertThat(r.getResponse().getStatus()).as(raw).isEqualTo(400);
            assertThat(r.getResponse().getContentAsString()).as(raw).contains("INVALID_PHONE");
        }
        assertPhoneStored(u, "+905321234567");
        assertThat(jdbc.queryForObject("select first_name from account where id = ?::uuid", String.class, u.accountId())).isEqualTo("Ali");
        // Over the length cap is bean validation.
        assertThat(putProfile(u, profile("Ali", "Veli", "0".repeat(31), null, null, null)).getResponse().getContentAsString()).contains("VALIDATION_FAILED");
    }

    @Test
    void nameRulesAreTheSameAsAtSignUp() throws Exception {
        Login u = plainUser();
        for (String bad : new String[]{"", " ", "Ali3", "<b>x</b>", "1Ali", "A\\u200Bli", "-Ali", "A".repeat(101)}) {
            MvcResult r = putProfile(u, profile(bad, "Veli", null, null, null, null));
            assertThat(r.getResponse().getStatus()).as("first '" + bad + "'").isEqualTo(400);
            assertThat(r.getResponse().getContentAsString()).contains("VALIDATION_FAILED");
            assertThat(putProfile(u, profile("Ali", bad, null, null, null, null)).getResponse().getStatus()).as("last '" + bad + "'").isEqualTo(400);
        }
        assertThat(putProfile(u, "{\"lastName\":\"Veli\"}").getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        assertThat(putProfile(u, profile("O'Neil-Ünal Jr.", "de la Cruz", null, null, null, null)).getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select first_name from account where id = ?::uuid", String.class, u.accountId())).isEqualTo("O'Neil-Ünal Jr.");
    }

    @Test
    void fieldsThatCannotBeChangedHereAreRefused() throws Exception {
        Login u = plainUser();
        for (String extra : new String[]{"\"email\":\"x@example.test\"", "\"birthDate\":\"2000-01-01\"", "\"accountType\":\"ADMIN\"",
                "\"status\":\"DISABLED\"", "\"tokenVersion\":5", "\"id\":\"" + java.util.UUID.randomUUID() + "\"", "\"emailVerified\":false"}) {
            MvcResult r = putProfile(u, "{\"firstName\":\"Ali\",\"lastName\":\"Veli\"," + extra + "}");
            assertThat(r.getResponse().getStatus()).as(extra).isEqualTo(400);
            assertThat(r.getResponse().getContentAsString()).contains("INVALID_REQUEST");
        }
        assertThat(jdbc.queryForObject("select account_type || email from account where id = ?::uuid", String.class, u.accountId()))
                .isEqualTo("USER" + u.email());
    }

    @Test
    void homeLocationMustBeConsistent() throws Exception {
        Login u = plainUser();
        int d = districtId(34, 0);
        int city = cityOf(d);
        int n = neighborhoodIn(d);
        int otherCityDistrict = districtId(6, 0); // Ankara
        int otherDistrictNeighborhood = jdbc.queryForObject("select id from neighborhood where district_id <> ? limit 1", Integer.class, d);

        assertCode(u, profile("Ali", "Veli", null, city, null, null), "HOME_LOCATION_INCOMPLETE");
        assertCode(u, profile("Ali", "Veli", null, null, d, null), "HOME_LOCATION_INCOMPLETE");
        assertCode(u, profile("Ali", "Veli", null, null, null, n), "HOME_LOCATION_INCOMPLETE");
        assertCode(u, profile("Ali", "Veli", null, city, otherCityDistrict, null), "UNKNOWN_DISTRICT");
        assertCode(u, profile("Ali", "Veli", null, 999_999, d, null), "UNKNOWN_CITY");
        assertCode(u, profile("Ali", "Veli", null, city, 999_999, null), "UNKNOWN_DISTRICT");
        assertCode(u, profile("Ali", "Veli", null, city, d, otherDistrictNeighborhood), "UNKNOWN_NEIGHBORHOOD");
        assertCode(u, profile("Ali", "Veli", null, city, d, 999_999_999), "UNKNOWN_NEIGHBORHOOD");
        assertThat(jdbc.queryForObject("select home_city_id is null from account where id = ?::uuid", Boolean.class, u.accountId())).isTrue();

        // City and district alone are fine, and so is the full set.
        assertThat(putProfile(u, profile("Ali", "Veli", null, city, d, null)).getResponse().getStatus()).isEqualTo(200);
        assertThat(putProfile(u, profile("Ali", "Veli", null, city, d, n)).getResponse().getStatus()).isEqualTo(200);
    }

    private void assertCode(Login u, String body, String code) throws Exception {
        MvcResult r = putProfile(u, body);
        assertThat(r.getResponse().getStatus()).as(code).isEqualTo(400);
        assertThat(r.getResponse().getContentAsString()).contains(code);
    }

    @Test
    void profileEditDoesNotTouchTokensAndWritesAnActivityEntryWithoutValues() throws Exception {
        Login u = plainUser();
        int tokenVersion = jdbc.queryForObject("select token_version from account where id = ?::uuid", Integer.class, u.accountId());
        assertThat(putProfile(u, profile("Zeynep", "Kaya", "0532 999 88 77", null, null, null)).getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select token_version from account where id = ?::uuid", Integer.class, u.accountId())).isEqualTo(tokenVersion);
        // The same access token still works.
        mvc.perform(authed(get(url(u)), u.token())).andExpect(status().isOk());
        String details = jdbc.queryForObject("select details::text from activity_log where subject_account_id = ?::uuid and action = 'ACCOUNT_PROFILE_UPDATED'",
                String.class, u.accountId());
        assertThat(details).contains("firstName", "phone").doesNotContain("Zeynep").doesNotContain("999");
    }

    @Test
    void profileGuards() throws Exception {
        Login a = plainUser();
        Login b = plainUser();
        Login admin = admin();
        String body = profile("Hacked", "Name", null, null, null, null);
        // Someone else's account: 403, nothing changes.
        mvc.perform(authed(putJson(url(b) + "/profile", body), a.token())).andExpect(status().isForbidden());
        // An admin may read but not edit.
        mvc.perform(authed(putJson(url(b) + "/profile", body), admin.token())).andExpect(status().isForbidden());
        mvc.perform(authed(get(url(b)), admin.token())).andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Test"));
        // No token.
        mvc.perform(putJson(url(b) + "/profile", body)).andExpect(status().isUnauthorized());
        // An account with an unverified email may not edit.
        String email = uniqueEmail();
        String login = registerAndLogin(email);
        mvc.perform(authed(putJson("/api/v1/accounts/" + read(login, "$.accountId") + "/profile", body), read(login, "$.accessToken")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
        assertThat(jdbc.queryForObject("select first_name from account where id = ?::uuid", String.class, b.accountId())).isEqualTo("Test");
    }

    @Test
    void aProviderManagerCanEditTheProfileToo() throws Exception {
        Login m = manager();
        assertThat(putProfile(m, profile("Mehmet", "Demir", "0555 123 45 67", null, null, null)).getResponse().getStatus()).isEqualTo(200);
        assertPhoneStored(m, "+905551234567");
    }

    // ---------------------------------------------------------------- branch interests

    @Test
    void interestsStartEmptyAndAreReplacedAsAWhole() throws Exception {
        Login u = plainUser();
        String url = url(u) + "/branch-interests";
        mvc.perform(authed(get(url), u.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        List<Integer> three = activeBranches(3);
        MvcResult r = putInterests(u, ids(three));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        mvc.perform(authed(get(url), u.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(three.get(0)))
                .andExpect(jsonPath("$[0].slug").isNotEmpty())
                .andExpect(jsonPath("$[0].nameTr").isNotEmpty())
                .andExpect(jsonPath("$[0].type").isNotEmpty());

        // Replace: the second one stays, the others go, a new one comes.
        List<Integer> four = activeBranches(4);
        MvcResult second = putInterests(u, ids(List.of(three.get(1), four.get(3))));
        assertThat(second.getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForList("select branch_id from account_branch_interest where account_id = ?::uuid order by branch_id", Integer.class, u.accountId()))
                .containsExactly(three.get(1), four.get(3));

        // Empty list clears.
        assertThat(putInterests(u, ids(List.of())).getResponse().getContentAsString()).isEqualTo("[]");
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, u.accountId())).isZero();
    }

    @Test
    void duplicateBranchIdsAreIgnored() throws Exception {
        Login u = plainUser();
        int b = activeBranches(1).get(0);
        MvcResult r = putInterests(u, ids(List.of(b, b, b)));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, u.accountId())).isEqualTo(1);
    }

    @Test
    void interestLimitUnknownInactiveAndBadBodies() throws Exception {
        Login u = plainUser();
        List<Integer> twentyOne = activeBranches(21);
        assertThat(twentyOne).hasSize(21);
        assertThat(putInterests(u, ids(twentyOne)).getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        assertThat(putInterests(u, ids(twentyOne.subList(0, 20))).getResponse().getStatus()).isEqualTo(200);

        // Unknown branch: nothing changes (the 20 stay).
        MvcResult unknown = putInterests(u, ids(List.of(twentyOne.get(0), 999_999)));
        assertThat(unknown.getResponse().getStatus()).isEqualTo(400);
        assertThat(unknown.getResponse().getContentAsString()).contains("UNKNOWN_BRANCH");
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, u.accountId())).isEqualTo(20);

        // An inactive branch is refused like an unknown one.
        int inactive = activeBranches(1).get(0);
        jdbc.update("update branch set active = false where id = ?", inactive);
        try {
            MvcResult r = putInterests(u, ids(List.of(inactive)));
            assertThat(r.getResponse().getStatus()).isEqualTo(400);
            assertThat(r.getResponse().getContentAsString()).contains("UNKNOWN_BRANCH");
        } finally {
            jdbc.update("update branch set active = true where id = ?", inactive);
        }

        assertThat(putInterests(u, "{}").getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        assertThat(putInterests(u, "{\"branchIds\":null}").getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        assertThat(putInterests(u, "{\"branchIds\":[null]}").getResponse().getContentAsString()).contains("VALIDATION_FAILED");
        assertThat(putInterests(u, "{\"branchIds\":[\"x\"]}").getResponse().getContentAsString()).contains("INVALID_REQUEST");
        assertThat(putInterests(u, "{\"branchIds\":[],\"accountId\":\"" + u.accountId() + "\"}").getResponse().getContentAsString()).contains("INVALID_REQUEST");
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, u.accountId())).isEqualTo(20);
    }

    @Test
    void interestGuards() throws Exception {
        Login a = plainUser();
        Login b = plainUser();
        Login admin = admin();
        Login m = manager();
        int branch = activeBranches(1).get(0);
        assertThat(putInterests(b, ids(List.of(branch))).getResponse().getStatus()).isEqualTo(200);

        String bUrl = url(b) + "/branch-interests";
        // Another user: 403 on both, nothing changes.
        mvc.perform(authed(get(bUrl), a.token())).andExpect(status().isForbidden());
        mvc.perform(authed(putJson(bUrl, ids(List.of())), a.token())).andExpect(status().isForbidden());
        // Admin reads but cannot write.
        mvc.perform(authed(get(bUrl), admin.token())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(authed(putJson(bUrl, ids(List.of())), admin.token())).andExpect(status().isForbidden());
        // No token.
        mvc.perform(get(bUrl)).andExpect(status().isUnauthorized());
        mvc.perform(putJson(bUrl, ids(List.of()))).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, b.accountId())).isEqualTo(1);

        // A provider-manager account has no interests.
        mvc.perform(authed(get(url(m) + "/branch-interests"), m.token())).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INTERESTS_FOR_USERS_ONLY"));
        mvc.perform(authed(putJson(url(m) + "/branch-interests", ids(List.of(branch))), m.token())).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INTERESTS_FOR_USERS_ONLY"));
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, m.accountId())).isZero();
    }

    @Test
    void interestsAreDeletedWithTheAccount() throws Exception {
        Login u = plainUser();
        putInterests(u, ids(activeBranches(2)));
        mvc.perform(authed(deleteJson(url(u), json("password", PASSWORD)), u.token())).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from account_branch_interest where account_id = ?::uuid", Integer.class, u.accountId())).isZero();
    }
}
