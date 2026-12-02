package com.courseman.api.entity.course;

import com.courseman.api.entity.common.AbstractEntity;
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
 * Disability types a course supports (doc 12, section 6). PK (course_id, disability_type).
 * <p>Service rule: at least one when the course approach is not STANDARD.
 */
@Entity
@Table(name = "course_disability_type")
public class CourseDisabilityTypeEntity extends AbstractEntity<CourseDisabilityTypeId> {

    @EmbeddedId
    private CourseDisabilityTypeId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("courseId")
    @JoinColumn(name = "course_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEntity course;

    @Override
    public CourseDisabilityTypeId getId() {
        return id;
    }

    public void setId(CourseDisabilityTypeId id) {
        this.id = id;
    }

    public CourseEntity getCourse() {
        return course;
    }

    public void setCourse(CourseEntity course) {
        this.course = course;
    }
}
