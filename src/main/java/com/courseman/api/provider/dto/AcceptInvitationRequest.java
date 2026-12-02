package com.courseman.api.provider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptInvitationRequest(@NotBlank @Size(max = 200) String token) {

    @Override
    public String toString() {
        return "AcceptInvitationRequest[hidden]";
    }
}
