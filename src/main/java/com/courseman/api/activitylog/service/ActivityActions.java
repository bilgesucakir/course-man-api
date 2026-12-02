package com.courseman.api.activitylog.service;

/**
 * Action names written to {@code activity_log.action} (doc 11). Plain strings, because later steps add their own
 * (course, application ...). Names only: the log never holds personal values.
 */
public final class ActivityActions {

    private ActivityActions() {
    }

    public static final String PROVIDER_CREATED = "PROVIDER_CREATED";
    public static final String PROVIDER_UPDATED = "PROVIDER_UPDATED";
    public static final String PROVIDER_DELETED = "PROVIDER_DELETED";
    public static final String LOCATION_CREATED = "LOCATION_CREATED";
    public static final String LOCATION_UPDATED = "LOCATION_UPDATED";
    public static final String LOCATION_DELETED = "LOCATION_DELETED";
    public static final String MEMBER_INVITED = "MEMBER_INVITED";
    public static final String INVITATION_REVOKED = "INVITATION_REVOKED";
    public static final String MEMBER_JOINED = "MEMBER_JOINED";
    public static final String MEMBER_ROLE_CHANGED = "MEMBER_ROLE_CHANGED";
    public static final String MEMBER_REMOVED = "MEMBER_REMOVED";
    public static final String MEMBER_LEFT = "MEMBER_LEFT";

    public static final String TARGET_PROVIDER = "PROVIDER";
    public static final String TARGET_LOCATION = "LOCATION";
    public static final String TARGET_INVITATION = "PROVIDER_INVITATION";
    public static final String TARGET_MEMBER = "PROVIDER_MEMBER";
}
