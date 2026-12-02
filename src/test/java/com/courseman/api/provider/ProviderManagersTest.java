package com.courseman.api.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.courseman.api.support.ProviderTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

class ProviderManagersTest extends ProviderTestBase {

    private String invite(Login owner, String providerId, String email, String role) throws Exception {
        MvcResult r = postAs(owner, "/api/v1/providers/" + providerId + "/invitations", json("email", email, "role", role));
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(201);
        return read(r.getResponse().getContentAsString(), "$.id");
    }

    private MvcResult accept(Login who, String token) throws Exception {
        return postAs(who, "/api/v1/provider-invitations/accept", json("token", token));
    }

    @Test
    void inviteAcceptFlowMakesTheInviteeAStaffMember() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");
        Login invitee = manager();

        MvcResult inviteResult = postAs(owner, "/api/v1/providers/" + providerId + "/invitations",
                json("email", invitee.email().toUpperCase(), "role", "STAFF"));
        assertThat(inviteResult.getResponse().getStatus()).isEqualTo(201);
        String inviteBody = inviteResult.getResponse().getContentAsString();
        assertThat(inviteBody).doesNotContain("token").doesNotContain("Hash");
        String token = mail.lastInvitationToken(invitee.email()).orElseThrow();
        assertThat(token).hasSizeGreaterThan(40);
        // Only the hash is stored.
        assertThat(jdbc.queryForObject("select token_hash from provider_invitation where id = ?::uuid", String.class, read(inviteBody, "$.id")))
                .isNotEqualTo(token).hasSize(64);

        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/invitations"), owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].role").value("STAFF")).andExpect(jsonPath("$[0].email").value(invitee.email()));

        MvcResult ok = accept(invitee, token);
        assertThat(ok.getResponse().getStatus()).as(ok.getResponse().getContentAsString()).isEqualTo(200);
        assertThat(read(ok.getResponse().getContentAsString(), "$.myRole")).isEqualTo("STAFF");
        assertThat(read(ok.getResponse().getContentAsString(), "$.id")).isEqualTo(providerId);

        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/members"), owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/invitations"), owner.token()))
                .andExpect(jsonPath("$.length()").value(0));
        // The token works once.
        Login another = manager();
        assertThat(accept(another, token).getResponse().getStatus()).isEqualTo(400);
        assertThat(accept(invitee, token).getResponse().getContentAsString()).contains("INVALID_INVITATION");

        // The staff member now reads the provider but cannot manage anything.
        mvc.perform(authed(get("/api/v1/providers/" + providerId), invitee.token())).andExpect(status().isOk());
        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/members"), invitee.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("OWNER_ONLY"));
        assertThat(postAs(invitee, "/api/v1/providers/" + providerId + "/invitations", json("email", uniqueEmail(), "role", "STAFF"))
                .getResponse().getContentAsString()).contains("OWNER_ONLY");

        // Log: invited, joined; no email address anywhere in it.
        assertThat(jdbc.queryForList("select action from activity_log where provider_id = ?::uuid order by id", String.class, providerId))
                .contains("MEMBER_INVITED", "MEMBER_JOINED");
        assertThat(jdbc.queryForObject("select count(*) from activity_log where details::text ilike '%@%'", Integer.class)).isZero();
    }

    @Test
    void wrongAccountCannotUseAnInvitation() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");
        Login invitee = manager();
        invite(owner, providerId, invitee.email(), "OWNER");
        String token = mail.lastInvitationToken(invitee.email()).orElseThrow();

        Login intruder = manager();
        MvcResult r = accept(intruder, token);
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        assertThat(r.getResponse().getContentAsString()).contains("INVITATION_EMAIL_MISMATCH");
        Login user = plainUser();
        assertThat(accept(user, token).getResponse().getStatus()).isEqualTo(403);
        assertThat(accept(invitee, "garbage-token").getResponse().getStatus()).isEqualTo(400);
        assertThat(jdbc.queryForObject("select count(*) from provider_member where provider_id = ?::uuid", Integer.class, providerId)).isEqualTo(1);

        // The invited account can still use it afterwards, as OWNER.
        assertThat(read(accept(invitee, token).getResponse().getContentAsString(), "$.myRole")).isEqualTo("OWNER");
    }

    @Test
    void expiredRevokedAndReplacedInvitationsAreRefused() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");

        Login expired = manager();
        String expiredId = invite(owner, providerId, expired.email(), "STAFF");
        String expiredToken = mail.lastInvitationToken(expired.email()).orElseThrow();
        jdbc.update("update provider_invitation set created_at = now() - interval '9 days', expires_at = now() - interval '2 days' where id = ?::uuid", expiredId);
        MvcResult r = accept(expired, expiredToken);
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(r.getResponse().getContentAsString()).contains("INVALID_INVITATION");
        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/invitations"), owner.token())).andExpect(jsonPath("$.length()").value(0));

        Login revoked = manager();
        String revokedId = invite(owner, providerId, revoked.email(), "STAFF");
        String revokedToken = mail.lastInvitationToken(revoked.email()).orElseThrow();
        mvc.perform(authed(delete("/api/v1/providers/" + providerId + "/invitations/" + revokedId), owner.token())).andExpect(status().isNoContent());
        assertThat(accept(revoked, revokedToken).getResponse().getStatus()).isEqualTo(400);
        mvc.perform(authed(delete("/api/v1/providers/" + providerId + "/invitations/" + revokedId), owner.token()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("INVITATION_NOT_FOUND"));

        // Inviting the same address again replaces the open invitation: the old token dies, the new one works.
        Login again = manager();
        invite(owner, providerId, again.email(), "STAFF");
        String oldToken = mail.lastInvitationToken(again.email()).orElseThrow();
        invite(owner, providerId, again.email(), "OWNER");
        String newToken = mail.lastInvitationToken(again.email()).orElseThrow();
        assertThat(newToken).isNotEqualTo(oldToken);
        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/invitations"), owner.token())).andExpect(jsonPath("$.length()").value(1));
        assertThat(accept(again, oldToken).getResponse().getStatus()).isEqualTo(400);
        assertThat(read(accept(again, newToken).getResponse().getContentAsString(), "$.myRole")).isEqualTo("OWNER");
    }

    @Test
    void anAccountInAnotherProviderCannotAccept_andInvitationsOfOtherProvidersAreHidden() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");
        Login busy = manager();
        String busyProviderId = read(createProvider(busy, "CLUB"), "$.id");
        String invitationId = invite(owner, providerId, busy.email(), "STAFF");
        String token = mail.lastInvitationToken(busy.email()).orElseThrow();

        MvcResult r = accept(busy, token);
        assertThat(r.getResponse().getStatus()).isEqualTo(409);
        assertThat(r.getResponse().getContentAsString()).contains("ALREADY_PROVIDER_MEMBER");

        // Another provider's owner cannot see or revoke it, not even through his own provider id.
        mvc.perform(authed(delete("/api/v1/providers/" + busyProviderId + "/invitations/" + invitationId), busy.token()))
                .andExpect(status().isNotFound());
        mvc.perform(authed(delete("/api/v1/providers/" + providerId + "/invitations/" + invitationId), busy.token()))
                .andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/providers/" + providerId + "/invitations"), busy.token())).andExpect(status().isForbidden());
        assertThat(postAs(busy, "/api/v1/providers/" + providerId + "/invitations", json("email", uniqueEmail(), "role", "STAFF"))
                .getResponse().getStatus()).isEqualTo(403);
        // A plain USER account cannot accept at all.
        assertThat(accept(plainUser(), token).getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void theLastOwnerCannotLeaveBeDemotedOrRemoved() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");
        String members = "/api/v1/providers/" + providerId + "/members/";
        Login staff = manager();
        addMember(providerId, staff.accountId(), "STAFF");

        mvc.perform(authed(putJson(members + owner.accountId(), json("role", "STAFF")), owner.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_OWNER"));
        mvc.perform(authed(delete(members + owner.accountId()), owner.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_OWNER"));

        // Staff can neither change roles nor remove others.
        mvc.perform(authed(putJson(members + staff.accountId(), json("role", "OWNER")), staff.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("OWNER_ONLY"));
        mvc.perform(authed(delete(members + owner.accountId()), staff.token())).andExpect(status().isForbidden());

        // Promote the staff member: now both are owners.
        mvc.perform(authed(putJson(members + staff.accountId(), json("role", "OWNER")), owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("OWNER"));
        // The first owner steps down to STAFF; the second is now the last owner and cannot step down.
        mvc.perform(authed(putJson(members + owner.accountId(), json("role", "STAFF")), owner.token())).andExpect(status().isOk());
        mvc.perform(authed(putJson(members + owner.accountId(), json("role", "OWNER")), owner.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("OWNER_ONLY")); // staff cannot promote itself
        mvc.perform(authed(putJson(members + staff.accountId(), json("role", "STAFF")), staff.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_OWNER"));
        mvc.perform(authed(delete(members + staff.accountId()), staff.token()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LAST_OWNER"));

        // The former owner (now STAFF) leaves: the account stays and can open its own provider (one at a time).
        mvc.perform(authed(delete(members + owner.accountId()), owner.token())).andExpect(status().isNoContent());
        mvc.perform(authed(get("/api/v1/providers/" + providerId), owner.token())).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from account where id = ?::uuid", Integer.class, owner.accountId())).isEqualTo(1);
        createProvider(owner, "INDIVIDUAL");
        // An unknown manager id.
        mvc.perform(authed(putJson(members + java.util.UUID.randomUUID(), json("role", "STAFF")), staff.token()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        mvc.perform(authed(delete(members + java.util.UUID.randomUUID()), staff.token()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        assertThat(jdbc.queryForList("select action from activity_log where provider_id = ?::uuid order by id", String.class, providerId))
                .contains("MEMBER_ROLE_CHANGED", "MEMBER_LEFT");
    }

    @Test
    void anOwnerRemovesAStaffMemberAndTheMemberListIsOwnerOnly() throws Exception {
        Login owner = manager();
        String providerId = read(createProvider(owner, "CLUB"), "$.id");
        Login staff = manager();
        addMember(providerId, staff.accountId(), "STAFF");
        Login stranger = manager();
        createProvider(stranger, "CLUB");
        String members = "/api/v1/providers/" + providerId + "/members";

        mvc.perform(authed(get(members), owner.token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("OWNER")).andExpect(jsonPath("$[0].password").doesNotExist());
        mvc.perform(authed(get(members), stranger.token())).andExpect(status().isForbidden());
        mvc.perform(authed(delete(members + "/" + staff.accountId()), stranger.token())).andExpect(status().isForbidden());

        mvc.perform(authed(delete(members + "/" + staff.accountId()), owner.token())).andExpect(status().isNoContent());
        mvc.perform(authed(get("/api/v1/providers/" + providerId), staff.token())).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from account where id = ?::uuid", Integer.class, staff.accountId())).isEqualTo(1);
        assertThat(jdbc.queryForList("select action from activity_log where provider_id = ?::uuid", String.class, providerId)).contains("MEMBER_REMOVED");
    }
}
