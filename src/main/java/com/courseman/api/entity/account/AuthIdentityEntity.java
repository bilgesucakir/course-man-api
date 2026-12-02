package com.courseman.api.entity.account;

import com.courseman.api.entity.common.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import com.courseman.api.entity.account.enums.AuthMethod;

/**
 * How an account signs in (doc 12, section 2).
 */
@Entity
@Table(name = "auth_identity", uniqueConstraints = {@UniqueConstraint(name = "uk_auth_identity_method_subject", columnNames = {"method", "subject"})})
public class AuthIdentityEntity extends CreatedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AccountEntity account;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 30)
    private AuthMethod method;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    public AccountEntity getAccount() {
        return account;
    }

    public void setAccount(AccountEntity account) {
        this.account = account;
    }

    public AuthMethod getMethod() {
        return method;
    }

    public void setMethod(AuthMethod method) {
        this.method = method;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
