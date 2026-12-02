package com.courseman.api.provider.dto;

import java.util.UUID;

public record KeyPersonResponse(UUID id, String name, String title, String phone, String email) {
}
