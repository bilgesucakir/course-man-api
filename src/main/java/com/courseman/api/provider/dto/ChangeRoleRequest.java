package com.courseman.api.provider.dto;

import com.courseman.api.entity.provider.enums.ProviderMemberRole;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull ProviderMemberRole role) {
}
