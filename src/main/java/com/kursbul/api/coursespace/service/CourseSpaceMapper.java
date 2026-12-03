package com.kursbul.api.coursespace.service;

import com.kursbul.api.coursespace.dto.AnnouncementResponse;
import com.kursbul.api.coursespace.dto.CourseMemberResponse;
import com.kursbul.api.coursespace.dto.EventResponse;
import com.kursbul.api.entity.application.ApplicationEntity;
import com.kursbul.api.entity.coursespace.AnnouncementEntity;
import com.kursbul.api.entity.coursespace.CourseEventEntity;

/** Entity to response mapping of the course space. */
final class CourseSpaceMapper {

    private CourseSpaceMapper() {
    }

    static AnnouncementResponse announcement(AnnouncementEntity a) {
        return new AnnouncementResponse(a.getId(), a.getCourse().getId(), a.getTitle(), a.getBody(), Boolean.TRUE.equals(a.getPinned()),
                a.getCreatedAt(), a.getUpdatedAt());
    }

    static EventResponse event(CourseEventEntity e) {
        return new EventResponse(e.getId(), e.getCourse().getId(), e.getCourse().getName(), e.getTitle(), e.getStartsAt(), e.getEndsAt(),
                e.getPlace(), e.getDescription(), e.getLinkUrl(), e.getCreatedAt(), e.getUpdatedAt());
    }

    static CourseMemberResponse member(ApplicationEntity a) {
        return new CourseMemberResponse(a.getId(), a.getApplicantFirstName(), a.getApplicantLastName(), a.getAcceptedAt());
    }
}
