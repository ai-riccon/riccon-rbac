package com.riccon.rbac.auth.infra;

import java.time.LocalDateTime;

/**
 * auth_session 表持久化记录。
 */
public class AuthSessionRecord {

    private Long id;
    private Long userId;
    private String tokenDigest;
    private LocalDateTime loginTime;
    private LocalDateTime lastActiveTime;
    private String sourceIp;
    private LocalDateTime absoluteExpireTime;
    private Integer sessionStatus;
    private LocalDateTime invalidTime;
    private Integer redisCleanupPending;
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

    public String getTokenDigest() {
        return tokenDigest;
    }

    public void setTokenDigest(String tokenDigest) {
        this.tokenDigest = tokenDigest;
    }

    public LocalDateTime getLoginTime() {
        return loginTime;
    }

    public void setLoginTime(LocalDateTime loginTime) {
        this.loginTime = loginTime;
    }

    public LocalDateTime getLastActiveTime() {
        return lastActiveTime;
    }

    public void setLastActiveTime(LocalDateTime lastActiveTime) {
        this.lastActiveTime = lastActiveTime;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp;
    }

    public LocalDateTime getAbsoluteExpireTime() {
        return absoluteExpireTime;
    }

    public void setAbsoluteExpireTime(LocalDateTime absoluteExpireTime) {
        this.absoluteExpireTime = absoluteExpireTime;
    }

    public Integer getSessionStatus() {
        return sessionStatus;
    }

    public void setSessionStatus(Integer sessionStatus) {
        this.sessionStatus = sessionStatus;
    }

    public LocalDateTime getInvalidTime() {
        return invalidTime;
    }

    public void setInvalidTime(LocalDateTime invalidTime) {
        this.invalidTime = invalidTime;
    }

    public Integer getRedisCleanupPending() {
        return redisCleanupPending;
    }

    public void setRedisCleanupPending(Integer redisCleanupPending) {
        this.redisCleanupPending = redisCleanupPending;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
