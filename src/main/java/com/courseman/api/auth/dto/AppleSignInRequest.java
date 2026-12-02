package com.courseman.api.auth.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Apple gives the name only on the first sign-in, to the app; the app passes it here. */
public record AppleSignInRequest(
        @NotBlank @Size(max = 4096) String identityToken,
        @NotBlank @Size(max = 200) String rawNonce,
        @Size(max = 2048) String authorizationCode,
        @Size(max = 100) @Pattern(regexp = "^[^\\p{Cntrl}<>]*$") String firstName,
        @Size(max = 100) @Pattern(regexp = "^[^\\p{Cntrl}<>]*$") String lastName,
        @Size(max = 100) @Pattern(regexp = "^[^\\p{Cntrl}]*$") String deviceLabel) {

    public AppleSignInRequest {
        authorizationCode = Text.trimToNull(authorizationCode);
        firstName = Text.trimToNull(firstName);
        lastName = Text.trimToNull(lastName);
        deviceLabel = Text.trimToNull(deviceLabel);
    }

    @Override
    public String toString() {
        return "AppleSignInRequest[hidden]";
    }
}
