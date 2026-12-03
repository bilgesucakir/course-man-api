package com.kursbul.api.activitylog.dto;

/** The kinds of actor shown in a history, and the filter {@code actorKind}. MANAGER = the provider's owner or staff. */
public enum ActorKind {
    MANAGER,
    USER,
    ADMIN,
    SYSTEM
}
