package com.courseman.api.account.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LinkAppleRequest(
        @NotBlank @Size(max = 4096) String identityToken,
        @NotBlank @Size(max = 200) String rawNonce,
        @Size(max = 2048) String authorizationCode) {

    public LinkAppleRequest {
        authorizationCode = Text.trimToNull(authorizationCode);
    }

    @Override
    public String toString() {
        return "LinkAppleRequest[hidden]";
    }
}
