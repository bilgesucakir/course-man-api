package com.courseman.api.entity.stats;

import com.courseman.api.entity.common.AbstractEntity;
import com.courseman.api.entity.course.CourseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Anonymous funnel counts per course and day: no user id, no IP (doc 12, section 13). PK (course_id, day).
 */
@Entity
@Table(name = "course_daily_counter")
public class CourseDailyCounterEntity extends AbstractEntity<CourseDailyCounterId> {

    @EmbeddedId
    private CourseDailyCounterId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("courseId")
    @JoinColumn(name = "course_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEntity course;

    @Column(name = "impressions", nullable = false)
    private Integer impressions = 0;

    @Column(name = "page_views", nullable = false)
    private Integer pageViews = 0;

    @Column(name = "contact_taps", nullable = false)
    private Integer contactTaps = 0;

    @Column(name = "apply_starts", nullable = false)
    private Integer applyStarts = 0;

    @Override
    public CourseDailyCounterId getId() {
        return id;
    }

    public void setId(CourseDailyCounterId id) {
        this.id = id;
    }

    public CourseEntity getCourse() {
        return course;
    }

    public void setCourse(CourseEntity course) {
        this.course = course;
    }

    public Integer getImpressions() {
        return impressions;
    }

    public void setImpressions(Integer impressions) {
        this.impressions = impressions;
    }

    public Integer getPageViews() {
        return pageViews;
    }

    public void setPageViews(Integer pageViews) {
        this.pageViews = pageViews;
    }

    public Integer getContactTaps() {
        return contactTaps;
    }

    public void setContactTaps(Integer contactTaps) {
        this.contactTaps = contactTaps;
    }

    public Integer getApplyStarts() {
        return applyStarts;
    }

    public void setApplyStarts(Integer applyStarts) {
        this.applyStarts = applyStarts;
    }
}
