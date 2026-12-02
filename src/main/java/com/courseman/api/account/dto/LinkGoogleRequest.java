package com.courseman.api.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LinkGoogleRequest(@NotBlank @Size(max = 4096) String idToken) {

    @Override
    public String toString() {
        return "LinkGoogleRequest[hidden]";
    }
}
