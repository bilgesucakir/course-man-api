package com.courseman.api.auth.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GoogleSignInRequest(
        @NotBlank @Size(max = 4096) String idToken,
        @Size(max = 100) @Pattern(regexp = "^[^\\p{Cntrl}]*$") String deviceLabel) {

    public GoogleSignInRequest {
        deviceLabel = Text.trimToNull(deviceLabel);
    }

    @Override
    public String toString() {
        return "GoogleSignInRequest[hidden]";
    }
}
