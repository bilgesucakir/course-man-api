package com.courseman.api.auth.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RefreshRequest(
        @NotBlank @Size(max = 200) String refreshToken,
        @Size(max = 100) @Pattern(regexp = "^[^\\p{Cntrl}]*$") String deviceLabel) {

    public RefreshRequest {
        deviceLabel = Text.trimToNull(deviceLabel);
    }

    @Override
    public String toString() {
        return "RefreshRequest[hidden]";
    }
}
