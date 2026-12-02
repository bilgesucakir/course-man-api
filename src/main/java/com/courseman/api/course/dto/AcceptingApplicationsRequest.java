package com.courseman.api.course.dto;

import jakarta.validation.constraints.NotNull;

/** Switch "accepting applications" on or off by hand (doc 02). {@code version} is the course version the caller read. */
public record AcceptingApplicationsRequest(@NotNull Boolean accepting, Integer version) {
}
