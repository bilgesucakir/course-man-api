package com.courseman.api.entity.coursespace;

import com.courseman.api.entity.account.AccountEntity;
import com.courseman.api.entity.common.AuditedEntity;
import com.courseman.api.entity.course.CourseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Announcement in a course space (doc 12, section 8).
 */
@Entity
@Table(name = "announcement")
public class AnnouncementEntity extends AuditedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEntity course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_account_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private AccountEntity authorAccount;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "body", nullable = false, length = 5000)
    private String body;

    @Column(name = "pinned", nullable = false)
    private Boolean pinned = false;

    public CourseEntity getCourse() {
        return course;
    }

    public void setCourse(CourseEntity course) {
        this.course = course;
    }

    public AccountEntity getAuthorAccount() {
        return authorAccount;
    }

    public void setAuthorAccount(AccountEntity authorAccount) {
        this.authorAccount = authorAccount;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Boolean getPinned() {
        return pinned;
    }

    public void setPinned(Boolean pinned) {
        this.pinned = pinned;
    }
}
