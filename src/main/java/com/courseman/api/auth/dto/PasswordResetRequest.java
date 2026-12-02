package com.courseman.api.auth.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(@NotBlank @Email @Size(max = 254) String email) {

    public PasswordResetRequest {
        email = Text.normalizeEmail(email);
    }

    @Override
    public String toString() {
        return "PasswordResetRequest[hidden]";
    }
}
