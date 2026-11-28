package com.sportsman.api.entity.review;

import com.sportsman.api.entity.account.AccountEntity;
import com.sportsman.api.entity.common.AuditedEntity;
import com.sportsman.api.entity.course.CourseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * A review of a course (doc 12, section 9).
 * <p>CHECK for the migration: {@code rating BETWEEN 1 AND 5}.
 * <p>Service rule: allowed only if the author has (or had) an ACCEPTED / LEFT application to the course.
 */
@Entity
@Table(name = "review", uniqueConstraints = {@UniqueConstraint(name = "uk_review_course_author", columnNames = {"course_id", "author_account_id"})})
public class ReviewEntity extends AuditedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CourseEntity course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_account_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AccountEntity authorAccount;

    @Column(name = "rating", nullable = false)
    private Short rating;

    @Column(name = "comment", length = 2000)
    private String comment;

    @Column(name = "provider_reply", length = 1000)
    private String providerReply;

    @Column(name = "provider_reply_at")
    private Instant providerReplyAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_reply_by")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private AccountEntity providerReplyBy;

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

    public Short getRating() {
        return rating;
    }

    public void setRating(Short rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getProviderReply() {
        return providerReply;
    }

    public void setProviderReply(String providerReply) {
        this.providerReply = providerReply;
    }

    public Instant getProviderReplyAt() {
        return providerReplyAt;
    }

    public void setProviderReplyAt(Instant providerReplyAt) {
        this.providerReplyAt = providerReplyAt;
    }

    public AccountEntity getProviderReplyBy() {
        return providerReplyBy;
    }

    public void setProviderReplyBy(AccountEntity providerReplyBy) {
        this.providerReplyBy = providerReplyBy;
    }
}
