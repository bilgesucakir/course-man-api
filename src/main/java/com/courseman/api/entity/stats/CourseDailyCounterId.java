package com.courseman.api.entity.stats;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link CourseDailyCounterEntity}.
 */
@Embeddable
public class CourseDailyCounterId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "day", nullable = false)
    private LocalDate day;

    public CourseDailyCounterId() {
    }

    public CourseDailyCounterId(UUID courseId, LocalDate day) {
        this.courseId = courseId;
        this.day = day;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public void setCourseId(UUID courseId) {
        this.courseId = courseId;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CourseDailyCounterId other)) {
            return false;
        }
        return Objects.equals(courseId, other.courseId)
                && Objects.equals(day, other.day);
    }

    @Override
    public int hashCode() {
        return Objects.hash(courseId, day);
    }
}
