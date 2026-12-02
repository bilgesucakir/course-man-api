package com.courseman.api.entity.course;

import com.courseman.api.entity.common.AbstractEntity;
import com.courseman.api.entity.reference.SubBranchEntity;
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
 * Sub-branches of a course (doc 12, section 6). PK (course_id, sub_branch_id).
 */
@Entity
@Table(name = "course_sub_branch")
public class CourseSubBranchEntity extends AbstractEntity<CourseSubBranchId> {

    @EmbeddedId
    private CourseSubBranchId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("courseId")
    @JoinColumn(name = "course_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEntity course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("subBranchId")
    @JoinColumn(name = "sub_branch_id")
    private SubBranchEntity subBranch;

    @Override
    public CourseSubBranchId getId() {
        return id;
    }

    public void setId(CourseSubBranchId id) {
        this.id = id;
    }

    public CourseEntity getCourse() {
        return course;
    }

    public void setCourse(CourseEntity course) {
        this.course = course;
    }

    public SubBranchEntity getSubBranch() {
        return subBranch;
    }

    public void setSubBranch(SubBranchEntity subBranch) {
        this.subBranch = subBranch;
    }
}
