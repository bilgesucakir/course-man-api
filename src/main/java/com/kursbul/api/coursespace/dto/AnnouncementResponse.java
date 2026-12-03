package com.kursbul.api.coursespace.dto;

import java.time.Instant;
import java.util.UUID;

/** An announcement. The author's account is never shown. */
public record AnnouncementResponse(UUID id, UUID courseId, String title, String body, boolean pinned, Instant createdAt, Instant updatedAt) {
}
