package com.kursbul.api.coursespace.service;

import com.kursbul.api.common.error.ApiException;
import com.kursbul.api.common.web.PageResponse;
import com.kursbul.api.coursespace.dto.AnnouncementResponse;
import com.kursbul.api.coursespace.dto.EventResponse;
import com.kursbul.api.entity.application.enums.ApplicationStatus;
import com.kursbul.api.repository.application.ApplicationRepository;
import com.kursbul.api.repository.coursespace.AnnouncementRepository;
import com.kursbul.api.repository.coursespace.CourseEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The member side of the course space (doc 20), read only. The account of the path is a member of a course while it
 * has an ACCEPTED application to it. Anyone else (a stranger, a former member, an applicant not yet accepted) gets the
 * same 404 COURSE_NOT_FOUND as for a course that does not exist. The check runs on every request, so access ends the
 * moment the application leaves ACCEPTED.
 */
@Service
public class MemberSpaceService {

    private final ApplicationRepository applications;
    private final AnnouncementRepository announcements;
    private final CourseEventRepository events;
    private final Clock clock;

    public MemberSpaceService(ApplicationRepository applications, AnnouncementRepository announcements, CourseEventRepository events, Clock clock) {
        this.applications = applications;
        this.announcements = announcements;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AnnouncementResponse> listAnnouncements(UUID accountId, UUID courseId, int page, int size) {
        requireMember(accountId, courseId);
        return PageResponse.of(announcements.findByCourse_Id(courseId, PageRequest.of(page, size, CourseSpaceService.ANNOUNCEMENT_ORDER)),
                CourseSpaceMapper::announcement);
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse getAnnouncement(UUID accountId, UUID courseId, UUID announcementId) {
        requireMember(accountId, courseId);
        return announcements.findByIdAndCourse_Id(announcementId, courseId).map(CourseSpaceMapper::announcement)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ANNOUNCEMENT_NOT_FOUND", "Announcement not found."));
    }

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> listEvents(UUID accountId, UUID courseId, boolean past, int page, int size) {
        requireMember(accountId, courseId);
        var result = past
                ? events.findPast(courseId, clock.instant(), PageRequest.of(page, size, CourseSpaceService.PAST_ORDER))
                : events.findUpcoming(courseId, clock.instant(), PageRequest.of(page, size, CourseSpaceService.UPCOMING_ORDER));
        return PageResponse.of(result, CourseSpaceMapper::event);
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(UUID accountId, UUID courseId, UUID eventId) {
        requireMember(accountId, courseId);
        return events.findByIdAndCourse_Id(eventId, courseId).map(CourseSpaceMapper::event)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found."));
    }

    /** Kurslarım "Upcoming events": events not over yet (from {@code from}, default now) of every course the account is accepted in, soonest first. */
    @Transactional(readOnly = true)
    public PageResponse<EventResponse> upcomingEvents(UUID accountId, Instant from, int page, int size) {
        Instant start = from == null ? clock.instant() : from;
        return PageResponse.of(events.findOfMemberCourses(accountId, ApplicationStatus.ACCEPTED, start,
                PageRequest.of(page, size, CourseSpaceService.UPCOMING_ORDER)), CourseSpaceMapper::event);
    }

    private void requireMember(UUID accountId, UUID courseId) {
        if (!applications.existsByAccount_IdAndCourse_IdAndStatus(accountId, courseId, ApplicationStatus.ACCEPTED)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found.");
        }
    }
}
