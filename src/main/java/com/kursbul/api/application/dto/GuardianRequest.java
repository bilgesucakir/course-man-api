package com.kursbul.api.application.dto;

import com.kursbul.api.common.text.Text;
import com.kursbul.api.entity.application.enums.GuardianRelationship;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The guardian of an applicant under 18 (doc 03). The client pre-fills it from the account. */
public record GuardianRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = Text.PERSON_NAME) String firstName,
        @NotBlank @Size(max = 100) @Pattern(regexp = Text.PERSON_NAME) String lastName,
        @NotBlank @Size(max = 30) String phone,
        @NotNull GuardianRelationship relationship) {

    public GuardianRequest {
        firstName = Text.normalizeName(firstName);
        lastName = Text.normalizeName(lastName);
    }

    @Override
    public String toString() {
        return "GuardianRequest[hidden]";
    }
}
