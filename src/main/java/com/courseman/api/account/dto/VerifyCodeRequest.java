package com.courseman.api.account.dto;

import com.courseman.api.common.text.Text;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyCodeRequest(@NotBlank @Pattern(regexp = "^[0-9]{6}$") String code) {

    public VerifyCodeRequest {
        code = Text.trim(code);
    }

    @Override
    public String toString() {
        return "VerifyCodeRequest[hidden]";
    }
}
