package com.courseman.api.common.error;

/** The one JSON error body of the API: {@code {"code": "...", "message": "..."}}. Never contains user input or secrets. */
public record ApiError(String code, String message) {
}
