package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;

/**
 * audit_login_log 持久化对象，字段与 DB-RBAC-001 表结构一一对应。
 */
public class AuditLoginLogRecord {

    /** 主键，雪花算法生成 */
    private Long id;
    /** 操作时间（UTC+8），分区键 */
    private LocalDateTime operateTime;
    /** 登录账号快照 */
    private String loginAccount;
    /** 事件类型编码 */
    private Integer eventType;
    /** 来源地址 */
    private String sourceIp;
    /** 结果状态编码 */
    private Integer resultStatus;
    /** 失败原因 */
    private String failureReason;
    /** 强制下线操作人用户标识 */
    private Long operatorId;
    /** 强制下线操作人账号快照 */
    private String operatorAccount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }

    public String getLoginAccount() {
        return loginAccount;
    }

    public void setLoginAccount(String loginAccount) {
        this.loginAccount = loginAccount;
    }

    public Integer getEventType() {
        return eventType;
    }

    public void setEventType(Integer eventType) {
        this.eventType = eventType;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp;
    }

    public Integer getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(Integer resultStatus) {
        this.resultStatus = resultStatus;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorAccount() {
        return operatorAccount;
    }

    public void setOperatorAccount(String operatorAccount) {
        this.operatorAccount = operatorAccount;
    }
}
