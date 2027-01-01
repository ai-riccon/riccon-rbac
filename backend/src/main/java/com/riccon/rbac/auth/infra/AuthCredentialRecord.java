package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;

/**
 * auth_credential 表持久化记录。
 */
public class AuthCredentialRecord {

    private Long id;
    private Long userId;
    private String passwordHash;
    private LocalDateTime passwordChangedTime;
    private Integer failedAttemptCount;
    private LocalDateTime lockUntilTime;
    private Integer passwordChangeRequired;
    private Integer version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getPasswordChangedTime() {
        return passwordChangedTime;
    }

    public void setPasswordChangedTime(LocalDateTime passwordChangedTime) {
        this.passwordChangedTime = passwordChangedTime;
    }

    public Integer getFailedAttemptCount() {
        return failedAttemptCount;
    }

    public void setFailedAttemptCount(Integer failedAttemptCount) {
        this.failedAttemptCount = failedAttemptCount;
    }

    public LocalDateTime getLockUntilTime() {
        return lockUntilTime;
    }

    public void setLockUntilTime(LocalDateTime lockUntilTime) {
        this.lockUntilTime = lockUntilTime;
    }

    public Integer getPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public void setPasswordChangeRequired(Integer passwordChangeRequired) {
        this.passwordChangeRequired = passwordChangeRequired;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
