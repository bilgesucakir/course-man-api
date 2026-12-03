package com.kursbul.api.coursespace.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * A member of a course space as the provider's staff sees it: the applicant (the student), not the account behind the
 * application. Never an email, phone or account id. {@code acceptedAt} is the time of the last change of the
 * application, which is the acceptance as long as it is ACCEPTED. To remove a member use the application's
 * {@code remove} action with {@code applicationId} (doc 19).
 */
public record CourseMemberResponse(UUID applicationId, String applicantFirstName, String applicantLastName, Instant acceptedAt) {
}
