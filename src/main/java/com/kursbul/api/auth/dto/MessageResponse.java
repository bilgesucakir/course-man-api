package com.kursbul.api.auth.dto;

/** A fixed, human-readable message for 202 answers. Same text whether or not the email exists. */
public record MessageResponse(String message) {
}
