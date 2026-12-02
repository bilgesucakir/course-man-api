package com.courseman.api.entity.course.enums;

public enum CourseStatus {
    DRAFT,
    PUBLISHED,
    /** Ended: kept for history, not editable, not in search (V10). */
    ARCHIVED
}
