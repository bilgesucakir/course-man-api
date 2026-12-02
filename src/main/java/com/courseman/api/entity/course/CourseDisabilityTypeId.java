package com.courseman.api.entity.course;

import com.courseman.api.entity.common.enums.DisabilityType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link CourseDisabilityTypeEntity}.
 */
@Embeddable
public class CourseDisabilityTypeId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "disability_type", nullable = false, length = 30)
    private DisabilityType disabilityType;

    public CourseDisabilityTypeId() {
    }

    public CourseDisabilityTypeId(UUID courseId, DisabilityType disabilityType) {
        this.courseId = courseId;
        this.disabilityType = disabilityType;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public void setCourseId(UUID courseId) {
        this.courseId = courseId;
    }

    public DisabilityType getDisabilityType() {
        return disabilityType;
    }

    public void setDisabilityType(DisabilityType disabilityType) {
        this.disabilityType = disabilityType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CourseDisabilityTypeId other)) {
            return false;
        }
        return Objects.equals(courseId, other.courseId)
                && Objects.equals(disabilityType, other.disabilityType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(courseId, disabilityType);
    }
}
