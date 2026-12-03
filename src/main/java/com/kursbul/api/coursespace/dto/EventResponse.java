package com.kursbul.api.coursespace.dto;

import java.time.Instant;
import java.util.UUID;

/** An event of a course space, with the course it belongs to (the combined "Upcoming events" list needs the name). */
public record EventResponse(UUID id, UUID courseId, String courseName, String title, Instant startsAt, Instant endsAt, String place,
                            String description, String linkUrl, Instant createdAt, Instant updatedAt) {
}
