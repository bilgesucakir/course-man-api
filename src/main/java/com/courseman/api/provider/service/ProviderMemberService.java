package com.courseman.api.provider.service;

import com.courseman.api.activitylog.service.ActivityActions;
import com.courseman.api.activitylog.service.ActivityLogService;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.entity.provider.ProviderMemberEntity;
import com.courseman.api.entity.provider.ProviderMemberId;
import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import com.courseman.api.provider.dto.MemberResponse;
import com.courseman.api.repository.provider.ProviderMemberRepository;
import com.courseman.api.repository.provider.ProviderRepository;
import com.courseman.api.security.Caller;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The managers of a provider (doc 02, "Managers and permissions"): list, change role, remove or leave.
 * Changes lock the provider row first, so two owners cannot demote or remove each other at the same time and
 * leave the provider without an owner.
 */
@Service
public class ProviderMemberService {

    private final ProviderMemberRepository members;
    private final ProviderRepository providers;
    private final ProviderAccess access;
    private final ActivityLogService activity;

    public ProviderMemberService(ProviderMemberRepository members, ProviderRepository providers, ProviderAccess access,
                                 ActivityLogService activity) {
        this.members = members;
        this.providers = providers;
        this.access = access;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(UUID providerId) {
        access.requireOwnerOrAdmin(providerId);
        access.load(providerId);
        return members.findAllWithAccount(providerId).stream()
                .map(m -> new MemberResponse(m.getAccount().getId(), m.getAccount().getFirstName(), m.getAccount().getLastName(),
                        m.getAccount().getEmail(), m.getRole(), m.getCreatedAt()))
                .toList();
    }

    @Transactional
    public MemberResponse changeRole(UUID providerId, UUID accountId, ProviderMemberRole newRole) {
        access.requireOwnerOrAdmin(providerId);
        lockProvider(providerId);
        ProviderMemberEntity member = findMember(providerId, accountId);
        ProviderMemberRole oldRole = member.getRole();
        if (oldRole != newRole) {
            if (oldRole == ProviderMemberRole.OWNER && members.countByRole(providerId, ProviderMemberRole.OWNER) <= 1) {
                throw lastOwner();
            }
            member.setRole(newRole);
            activity.record(Caller.accountId(), access.actorRole(providerId), providerId, accountId,
                    ActivityActions.MEMBER_ROLE_CHANGED, ActivityActions.TARGET_MEMBER, accountId,
                    Map.of("from", oldRole.name(), "to", newRole.name()));
        }
        return new MemberResponse(accountId, member.getAccount().getFirstName(), member.getAccount().getLastName(),
                member.getAccount().getEmail(), member.getRole(), member.getCreatedAt());
    }

    /** An owner removes a manager, or a manager leaves ({@code accountId} is the caller). The account itself stays. */
    @Transactional
    public void remove(UUID providerId, UUID accountId) {
        boolean leaving = Caller.accountId().equals(accountId);
        if (!leaving) {
            access.requireOwnerOrAdmin(providerId);
        }
        lockProvider(providerId);
        ProviderMemberEntity member = findMember(providerId, accountId);
        if (member.getRole() == ProviderMemberRole.OWNER && members.countByRole(providerId, ProviderMemberRole.OWNER) <= 1) {
            throw lastOwner();
        }
        ProviderMemberRole role = member.getRole();
        var actor = access.actorRole(providerId);
        members.delete(member);
        members.flush();
        activity.record(Caller.accountId(), actor, providerId, accountId,
                leaving ? ActivityActions.MEMBER_LEFT : ActivityActions.MEMBER_REMOVED, ActivityActions.TARGET_MEMBER, accountId,
                Map.of("role", role.name()));
    }

    private void lockProvider(UUID providerId) {
        providers.findByIdForUpdate(providerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROVIDER_NOT_FOUND", "Provider not found."));
    }

    private ProviderMemberEntity findMember(UUID providerId, UUID accountId) {
        return members.findById(new ProviderMemberId(providerId, accountId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Manager not found."));
    }

    private static ApiException lastOwner() {
        return new ApiException(HttpStatus.CONFLICT, "LAST_OWNER",
                "A provider needs at least one owner. Make someone else an owner first.");
    }
}
