package com.sportsman.api.entity.course;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key of {@link CourseSubBranchEntity}.
 */
@Embeddable
public class CourseSubBranchId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Column(name = "sub_branch_id", nullable = false)
    private Integer subBranchId;

    public CourseSubBranchId() {
    }

    public CourseSubBranchId(UUID courseId, Integer subBranchId) {
        this.courseId = courseId;
        this.subBranchId = subBranchId;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public void setCourseId(UUID courseId) {
        this.courseId = courseId;
    }

    public Integer getSubBranchId() {
        return subBranchId;
    }

    public void setSubBranchId(Integer subBranchId) {
        this.subBranchId = subBranchId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CourseSubBranchId other)) {
            return false;
        }
        return Objects.equals(courseId, other.courseId)
                && Objects.equals(subBranchId, other.subBranchId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(courseId, subBranchId);
    }
}
